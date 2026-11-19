#!/usr/bin/env python3
"""Writes a demo database for a beekeeping operation that has worked with the app for three years.

Usage: python3 tools/seed-demo.py OUTPUT.db

The database is built from the newest Room schema in core/data/schemas, so the app opens it like one of its own.
Everything in it is invented: names, places, numbers. The operation: 5 apiaries, 80 colonies, 3 employees, 2 vehicles.
Meant for tests in an emulator, never for a device with real data.
"""
import glob
import json
import os
import random
import sqlite3
import sys
import uuid
from datetime import date, datetime, timedelta, timezone

TODAY = date(2026, 11, 18)
START = date(2023, 9, 1)
rnd = random.Random(20261118)
DEVICE = str(uuid.UUID(int=0xDE71CE))


def newest_schema():
    files = glob.glob(os.path.join(os.path.dirname(__file__), "..", "core", "data", "schemas", "*", "*.json"))
    return max(files, key=lambda f: int(os.path.basename(f).split(".")[0]))


def uid(kind, n):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, f"hivedirector-demo/{kind}/{n}"))


def ms(day, hour=9):
    return int(datetime(day.year, day.month, day.day, hour, tzinfo=timezone.utc).timestamp() * 1000)


class Db:
    def __init__(self, path):
        if os.path.exists(path):
            os.remove(path)
        self.con = sqlite3.connect(path)
        schema = json.load(open(newest_schema()))["database"]
        self.version = schema["version"]
        for entity in schema["entities"]:
            self.con.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
            for index in entity.get("indices", []):
                self.con.execute(index["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
        for query in schema.get("setupQueries", []):
            self.con.execute(query)
        self.con.execute(f"PRAGMA user_version = {self.version}")
        self.counts = {}

    def add(self, table, key, day=None, **fields):
        n = self.counts[table] = self.counts.get(table, 0) + 1
        row = {"id": uid(table, key if key is not None else n), "version": 1, "updatedAt": ms(day or START), "updatedBy": DEVICE,
               "deletedAt": None, "syncedVersion": None, **fields}
        self.con.execute(
            f"INSERT INTO {table} ({','.join(row)}) VALUES ({','.join('?' * len(row))})",
            [int(v) if isinstance(v, bool) else (v.isoformat() if isinstance(v, date) else v) for v in row.values()],
        )
        return row["id"]


def between(a, b):
    return a + timedelta(days=rnd.randint(0, max(0, (b - a).days)))


def main(path):
    db = Db(path)
    # --- people, vehicles, contacts
    persons = [db.add("person", n, name=name, active=True) for n, name in enumerate(["Hans Beispiel", "Maria Muster", "Luca Demo"])]
    vehicles = [db.add("vehicle", n, name=name, plate=plate, active=True) for n, (name, plate) in enumerate([("Transporter", "BZ 123 AB"), ("Pickup", "BZ 456 CD")])]
    contacts = [db.add("contact", n, name=name, phone=phone, notes="Wiese") for n, (name, phone) in enumerate([("Anna Huber", "+39 0471 000001"), ("Peter Gruber", "+39 0471 000002")])]
    # --- apiaries
    sites = [("Kalterer Hang", "Kaltern", 46.4087, 11.2398), ("Etschtal Süd", "Auer", 46.3466, 11.2988), ("Ritten Wiese", "Oberbozen", 46.5206, 11.4417),
             ("Eppan Obstgarten", "Eppan", 46.4665, 11.2579), ("Tschögglberg", "Jenesien", 46.5259, 11.3303)]
    apiaries = [db.add("apiary", n, name=name, locationText=place, latitude=lat, longitude=lon, notes=None, contactId=contacts[n] if n < 2 else None)
                for n, (name, place, lat, lon) in enumerate(sites)]
    # --- hives, colonies, placements
    types = ["DADANT", "DADANT", "ZANDER", "DEUTSCH_NORMALMASS"]
    hive_ids, colony_ids, colony_site, colony_start, colony_hive = [], [], {}, {}, {}
    hive_n = 0
    for site, apiary in enumerate(apiaries):
        for k in range(18 if site < 4 else 18):
            hive_n += 1
            number = f"{'KHEARS'[site]}-{k + 1:02d}"
            retired = k >= 17
            hid = db.add("hive", hive_n, day=START, number=number, name=None, status="RETIRED" if retired else "ACTIVE", notes=None, type=types[hive_n % 4], ownTypeId=None)
            hive_ids.append((hid, apiary, site, number, retired))
            db.add("hive_stay", hive_n, hiveId=hid, apiaryId=apiary, fromDate=START, toDate=None)
    active_slots = [h for h in hive_ids if not h[4]]            # 85 usable hives
    rnd.shuffle(active_slots)
    n_col = 0
    origins = ["SWARM", "SPLIT", "PURCHASED", "SPLIT", "SPLIT"]
    for slot in range(80):
        hid, apiary, site, number, _ = active_slots[slot]
        n_col += 1
        start = START if slot < 55 else between(date(2024, 4, 1), date(2025, 6, 30))
        cid = db.add("colony", n_col, day=start, name=f"Volk {number}", origin=origins[slot % 5], originNotes=None, status="ACTIVE",
                     inspectionIntervalDays=None, notes=None, breedingExclusion=None)
        colony_ids.append(cid); colony_site[cid] = site; colony_start[cid] = start; colony_hive[cid] = hid
        db.add("colony_placement", n_col, day=start, colonyId=cid, hiveId=hid, fromDate=start, toDate=None)
    # colonies that are gone (dead, sold, merged), in the five hives that stay free for them, one after the other
    gone = []
    for k, status in enumerate(["DEAD", "DEAD", "DEAD", "SOLD", "SOLD", "MERGED", "MERGED", "MERGED", "MERGED", "MERGED", "DEAD", "DEAD", "DEAD", "DEAD"]):
        n_col += 1
        start = START + timedelta(days=330 * (k // 5))
        end = start + timedelta(days=rnd.randint(120, 290))
        hid = active_slots[80 + k % 5][0]
        cid = db.add("colony", n_col, day=end, name=f"Altvolk {k + 1}", origin="SWARM", originNotes=None, status=status, inspectionIntervalDays=None, notes=None, breedingExclusion=None)
        db.add("colony_placement", f"gone{k}", colonyId=cid, hiveId=hid, fromDate=start, toDate=end)
        gone.append((cid, start, end))
    # --- queens: 8 breeding queens, one per colony, and the predecessors
    queens = []
    q_n = 0

    def queen(year, mother=None, mother_text=None, status="ACTIVE", status_date=None, line="Troiseck", number=True, breeding=False):
        nonlocal q_n
        q_n += 1
        return db.add("queen", q_n, day=date(year, 6, 1), studbookNumber=f"BZ {q_n:03d}-{year}" if number else None, year=year, marked=True, clipped=False,
                      breed="CARNICA", line=line, origin="OWN_REARING" if mother or breeding else "PURCHASED", status=status, statusDate=status_date,
                      motherId=mother, motherText=mother_text, father="DRONE_COLONY" if mother else None, fatherQueenId=None, fatherText="Belegstelle Prader Alm" if mother else None,
                      mating="MATING_STATION" if mother else None, matingPlace="Prader Alm" if mother else None, matingDate=date(year, 6, 20) if mother else None, notes=None)

    grand = [queen(2023, mother_text="Zucht Huber 2022", breeding=True) for _ in range(3)]
    mothers = [queen(2024, mother=rnd.choice(grand), breeding=True) for _ in range(5)]
    assign_n = 0

    def assign(queen_id, colony_id, frm, to=None):
        nonlocal assign_n
        assign_n += 1
        db.add("queen_assignment", assign_n, day=frm, colonyId=colony_id, queenId=queen_id, fromDate=frm, toDate=to)

    breeding_colonies = colony_ids[:10]
    for i, cid in enumerate(colony_ids):
        start = colony_start[cid]
        if i < 3:                                    # colonies headed by a grandmother queen
            assign(grand[i], cid, start); queens.append(grand[i]); continue
        if i < 8:
            assign(mothers[i - 3], cid, start); queens.append(mothers[i - 3]); continue
        if rnd.random() < 0.45 and start < TODAY - timedelta(days=240):   # the queen was replaced once
            change = between(start + timedelta(days=60), min(TODAY - timedelta(days=5), start + timedelta(days=700)))
            old = queen(min(rnd.choice([2023, 2024, 2025]), start.year), mother=None, mother_text="Zucht Huber", status="REPLACED", status_date=change)
            assign(old, cid, start, change)
            new = queen(change.year, mother=rnd.choice(mothers))
            assign(new, cid, change)
        else:
            year = min(rnd.choice([2023, 2024, 2025]), start.year)
            q = queen(year, mother=rnd.choice(mothers) if year >= 2025 else None, mother_text="Zucht Huber" if year < 2025 else None, number=rnd.random() < 0.8)
            assign(q, cid, start)
    for cid, start, end in gone:
        q = queen(start.year, mother_text="Zukauf", status="DEAD", status_date=end)
        assign(q, cid, start, end)
    for cid in colony_ids[3:6]:
        db.con.execute("UPDATE colony SET breedingExclusion = ? WHERE id = ?", [rnd.choice(["CHALKBROOD", "STONEBROOD", "OTHER"]), cid])
    # --- yearly breeding assessments (BT-06): in-wintering of a year and out-wintering the spring after
    a_n = 0
    for cid in colony_ids:
        for year in (2023, 2024, 2025):
            if colony_start[cid] > date(year, 10, 1) or rnd.random() < 0.2:
                continue
            a_n += 1
            streets_in = rnd.randint(6, 12)
            out = None if year == 2025 and rnd.random() < 0.3 else max(0, streets_in - rnd.randint(0, 5))
            db.add("breeding_assessment", a_n, day=date(year, 11, 1), colonyId=cid, year=year,
                   springDevelopment=rnd.choice([4, 5, 6, 7, 8]) if rnd.random() < 0.8 else None,
                   earlyFlowStrength=rnd.choice([4, 5, 6, 7, 8]) if rnd.random() < 0.8 else None, winteringIn=streets_in, winteringOut=out)
    # --- Körung results (KO-01) of some breeding queens; counts as text CODE=n;CODE=n, one in four a little outside the limits
    k_n = 0
    for index, qid in enumerate(queens[:6]):
        for year in (2025, 2026):
            k_n += 1
            d = date(year, 9, rnd.randint(1, 20))
            medium = rnd.randint(2, 14) if (index + year) % 4 else rnd.randint(18, 24)
            felt_equal = rnd.randint(8, 24)
            counts = {"HAIR_SHORT": 50 - medium, "HAIR_MEDIUM": medium, "FELT_BROAD": 50 - felt_equal, "FELT_EQUAL": felt_equal,
                      "WORKER_MARK_OE": 50 - rnd.randint(0, 12), "WORKER_MARK_E": rnd.randint(0, 12), "COLOUR_GREY": 50}
            counts["WORKER_MARK_OE"] = 50 - counts["WORKER_MARK_E"]
            db.add("koerung_result", k_n, day=d, queenId=qid, date=d, kind="FULL" if year == 2025 else "PARTIAL_1", wingsQueen=1, workers=50, drones=25,
                   cubitalIndexHundredths=rnd.randint(235, 285), hantelIndexHundredths=rnd.randint(390, 450), discoidalShiftHundredths=rnd.randint(-40, 10),
                   counts=";".join(f"{k}={v}" for k, v in sorted(counts.items())))
    # --- varroa tests of the breeding colonies and of a third of the others
    t_n = 0
    for cid in breeding_colonies:
        for year in (2025, 2026):
            for month in (7, 9):
                t_n += 1
                d = date(year, month, rnd.randint(1, 25))
                if d > TODAY:
                    continue
                db.add("needle_test", t_n, day=d, colonyId=cid, date=d, cellsTested=100, cellsCleared=rnd.randint(62, 98))
    for cid in colony_ids[::3]:
        for year in (2025, 2026):
            t_n += 1
            d = date(year, rnd.choice([7, 8, 9]), rnd.randint(1, 25))
            if d > TODAY:
                continue
            empty = rnd.randint(780, 880)
            db.add("sugar_test", t_n, day=d, colonyId=cid, date=d, grossWeightTenths=empty + rnd.randint(500, 800), emptyWeightTenths=empty, mites=rnd.randint(0, 14))
    # --- inspections
    i_n = 0
    seasons = [(date(2024, 3, 20), date(2024, 10, 1)), (date(2025, 3, 20), date(2025, 10, 1)), (date(2026, 3, 20), date(2026, 10, 15))]
    notes = [None, None, None, "Brutnest kompakt", "Weiselzellen entfernt", "Futter knapp", "sehr sanft", "Drohnenrahmen geschnitten"]
    for cid in colony_ids:
        site_person = persons[colony_site[cid] % 3]
        base = rnd.choice([5, 6, 6, 7, 7, 8])      # a colony's character in half points: 2.5 to 4
        for a, b in seasons:
            d = max(a, colony_start[cid])
            while d < b:
                i_n += 1
                month = d.month
                strength = rnd.choice([2, 3, 3, 4, 4, 5]) if month in (5, 6, 7) else rnd.choice([1, 2, 3, 3, 4])
                db.add("inspection", i_n, day=d, colonyId=cid, hiveId=colony_hive[cid], date=d, strength=strength, broodFrames=rnd.randint(3, 14) if month < 10 else rnd.randint(0, 4),
                       eggsSeen=rnd.random() < 0.9, openBroodSeen=rnd.random() < 0.9, cappedBroodSeen=rnd.random() < 0.9, queenSeen=rnd.random() < 0.4,
                       queenCells=rnd.choice(["NONE", "NONE", "NONE", "NONE", "PLAY_CUPS", "SWARM"]) if month in (4, 5, 6) else "NONE",
                       queenlessSuspected=rnd.random() < 0.03, foodStores=rnd.randint(1, 5), notes=rnd.choice(notes), personId=site_person,
                       gentleness=min(8, max(2, base + rnd.choice([-1, 0, 0, 1]))) if rnd.random() < 0.6 else None,
                       calmness=min(8, max(2, base + rnd.choice([-1, 0, 0, 1]))) if rnd.random() < 0.6 else None,
                       swarmTendency=min(8, max(2, base + rnd.choice([-2, -1, 0, 1]))) if month in (4, 5, 6, 7) and rnd.random() < 0.5 else None)
                d += timedelta(days=rnd.randint(14, 30))
    # --- medicine purchases and treatments
    purchases = {}
    for year in (2023, 2024, 2025, 2026):
        for product, ingredient, month in (("Ameisensäure 60 %", "Ameisensäure", 7), ("Oxalsäure 3,5 %", "Oxalsäure", 11)):
            d = date(year, month, 1)
            if d <= TODAY:
                purchases[(year, product)] = db.add("medicine_purchase", f"{year}{product}", day=d, product=product, activeIngredient=ingredient, batchNumber=f"CH{year}{month:02d}", purchasedOn=d, supplier="Imkereibedarf Süd", quantity="10 l", notes=None)
    t_i = 0
    for cid in colony_ids:
        for year in (2024, 2025, 2026):
            for product, dose, month, days, wd in (("Ameisensäure 60 %", "Langzeitverdunster", 8, 14, 0), ("Oxalsäure 3,5 %", "50 ml träufeln", 12 if year < 2026 else 11, 1, 0)):
                d = date(year, month, rnd.randint(2, 20))
                if d > TODAY or d < colony_start[cid]:
                    continue
                t_i += 1
                db.add("treatment", t_i, day=d, colonyId=cid, date=d, endDate=d + timedelta(days=days) if days > 1 else None, product=product, dose=dose, withdrawalDays=wd, notes=None,
                       personId=persons[colony_site[cid] % 3], purchaseId=purchases.get((year, product)))
    # --- honey: batches, entries, removals, extractions, fillings, analyses
    batch_ids, b_n = [], 0
    for year, count in ((2024, 4), (2025, 5), (2026, 5)):
        for k in range(count):
            b_n += 1
            d = date(year, 5, 20) + timedelta(days=k * 21)
            if d > TODAY:
                continue
            bid = db.add("harvest_batch", b_n, day=d, code=f"{year}-{k + 1:02d}", date=d, extractorName="Schleuder 12er", honeyType=["Blüte", "Blüte", "Linde", "Wald", "Wald"][k],
                         notes=None, containerId=None, emptiedOn=None, qualityClass=None, qualityMark=False)
            batch_ids.append((bid, d, year))
            total = 0
            for cid in rnd.sample(colony_ids, 45):
                if colony_start[cid] > d:
                    continue
                grams = rnd.randint(6, 22) * 1000
                total += grams
                db.add("harvest_entry", f"{b_n}-{cid}", day=d, batchId=bid, colonyId=cid, amountGrams=grams)
            db.add("harvest_extraction", b_n, day=d, batchId=bid, date=d, personId=persons[0], amountGrams=total, waterMilli=rnd.randint(15500, 17800))
            db.add("harvest_filling", b_n, day=d + timedelta(days=3), batchId=bid, date=d + timedelta(days=3), jars=total // 500, labelFrom=None, labelTo=None, jarGrams=500, notes=None, jarItemId=None, lidItemId=None, labelItemId=None)
            if k % 2 == 0:
                db.add("harvest_analysis", b_n, day=d + timedelta(days=30), batchId=bid, date=d + timedelta(days=30), lab="Labor Laimburg", waterMilli=rnd.randint(15500, 17800),
                       hmfMilli=rnd.randint(2000, 9000), diastaseMilli=rnd.randint(14000, 30000), sugarSumMilli=None, sucroseMilli=None, insolubleMilli=None, freeAcidsMilli=None, conductivityMilli=None, notes=None)
    # removals of honey per colony before the extraction (BT-08): each colony 1 to 3 times a year, some never
    r_n = 0
    for cid in colony_ids:
        strength = rnd.choice([0.6, 0.9, 1.0, 1.0, 1.2, 1.5])
        for year in (2024, 2025, 2026):
            for month, day in ((5, 25), (6, 28), (8, 2)):
                d = date(year, month, day) + timedelta(days=rnd.randint(-3, 3))
                if d > TODAY or d < colony_start[cid] or rnd.random() < 0.15:
                    continue
                r_n += 1
                db.add("harvest_removal", r_n, day=d, colonyId=cid, date=d, combs=None, amountGrams=int(rnd.randint(5, 14) * strength) * 1000, amountEntered=True,
                       honeyType=["Blüte", "Linde", "Wald"][month % 3], personId=persons[0], extractionId=None)
    for n in range(6):
        d = date(2024 + n // 2, 6 if n % 2 == 0 else 9, 14)
        if d <= TODAY:
            db.add("harvest_cleaning", n, day=d, date=d, cleaned="ROOM,EQUIPMENT", checked="RUST,LIDS", agent="Geschirrspülmittel", personId=persons[1], notes=None)
    # --- tasks
    for n in range(36):
        d = TODAY + timedelta(days=rnd.randint(-40, 60))
        done = d < TODAY - timedelta(days=3)
        db.add("task", n, day=TODAY - timedelta(days=60), colonyId=rnd.choice(colony_ids) if n % 2 else None, dueDate=d,
               title=rnd.choice(["Futter prüfen", "Honigraum geben", "Einwintern", "Mäuseschutz anbringen", "Waben einschmelzen", "Drohnenrahmen schneiden"]),
               notes=None, doneAt=ms(d) if done else None, apiaryId=None if n % 2 else rnd.choice(apiaries), personId=rnd.choice(persons), containerId=None)
    # --- working time and trips
    e_n = 0
    for p in persons:
        d = START
        while d <= TODAY:
            if d.weekday() < 5 and rnd.random() < 0.35 and (d.month in range(3, 11) or rnd.random() < 0.2):
                e_n += 1
                db.add("time_entry", e_n, day=d, personId=p, date=d, durationMinutes=rnd.choice([90, 120, 180, 240, 300, 360]),
                       activity=rnd.choice(["INSPECTION", "INSPECTION", "TREATMENT", "HARVEST", "HONEY_PROCESSING", "FEEDING", "APIARY_WORK", "WORKSHOP"]),
                       apiaryId=rnd.choice(apiaries), colonyId=None, notes=None)
            d += timedelta(days=1)
    km, t_n = {v: 10000 for v in vehicles}, 0
    for d in sorted({between(START, TODAY) for _ in range(260)}):
        t_n += 1
        v = rnd.choice(vehicles)
        dist = rnd.randint(12, 55)
        db.add("trip", t_n, day=d, personId=rnd.choice(persons), vehicleId=v, date=d, distanceKm=dist, startKm=km[v], endKm=km[v] + dist, fromApiaryId=None,
               fromText="Lager", toApiaryId=rnd.choice(apiaries), toText=None, purpose="Betreuung")
        km[v] += dist
    # --- stock, products, customers, sales, bookings
    items = {}
    for n, (name, kind, unit, minimum) in enumerate([("Glas 500 g", "JARS", "PIECE", 200_000), ("Glas 250 g", "JARS", "PIECE", 100_000), ("Deckel TO 63", "LIDS", "PIECE", 300_000),
                                                      ("Etiketten", "LABELS", "PIECE", 200_000), ("Zuckersirup", "FEED", "KG", 100_000), ("Ameisensäure 60 %", "TREATMENT", "LITRE", 3_000),
                                                      ("Oxalsäure", "TREATMENT", "LITRE", 3_000), ("Mittelwände", "FRAMES", "PIECE", 100_000)]):
        items[name] = db.add("stock_item", n, name=name, kind=kind, unit=unit, minimumMilli=minimum, place="Lager", active=True, notes=None)
    s_n = 0
    for name, item in items.items():
        for year in (2024, 2025, 2026):
            s_n += 1
            d = date(year, 4, rnd.randint(1, 20))
            db.add("stock_booking", s_n, day=d, itemId=item, date=d, quantityMilli=rnd.randint(300, 900) * 1000, reason="PURCHASE", notes=None)
            s_n += 1
            d = date(year, 9, rnd.randint(1, 20))
            if d <= TODAY:
                db.add("stock_booking", s_n, day=d, itemId=item, date=d, quantityMilli=-rnd.randint(100, 500) * 1000, reason="USE", notes=None)
    products = [db.add("product", n, name=name, honeyType=honey, jarGrams=g, consumerPriceCents=price, retailerPriceCents=int(price * 0.75), active=True)
                for n, (name, honey, g, price) in enumerate([("Blütenhonig 500 g", "Blüte", 500, 850), ("Lindenhonig 500 g", "Linde", 500, 950), ("Waldhonig 500 g", "Wald", 500, 1050), ("Blütenhonig 250 g", "Blüte", 250, 500)])]
    customers = [db.add("customer", n, name=name, retailer=n < 3, phone=None, address=None, notes=None, active=True)
                 for n, name in enumerate(["Hofladen Eppan", "Bäckerei Kaltern", "Gasthof Ritten", "Frau Egger", "Herr Pichler", "Familie Oberhofer", "Frau Mair", "Herr Tschurtschenthaler"])]
    sale_n = 0
    for bid, d, year in batch_ids:
        for k in range(rnd.randint(6, 12)):
            sale_n += 1
            sd = min(TODAY, d + timedelta(days=rnd.randint(10, 150)))
            sid = db.add("sale", sale_n, day=sd, date=sd, customerId=rnd.choice(customers), notes=None)
            pr = rnd.randint(0, 3)
            db.add("sale_line", sale_n, day=sd, saleId=sid, productId=products[pr], batchId=bid, jarGrams=250 if pr == 3 else 500, jars=rnd.randint(6, 48), grams=None,
                   unitPriceCents=[850, 950, 1050, 500][pr], vatPermille=40)
    db.add("honey_correction", 1, day=date(2025, 12, 1), batchId=batch_ids[2][0], date=date(2025, 12, 1), jarGrams=500, jars=4, grams=None, reason="BREAKAGE", notes=None)
    b_n = 0
    sub = db.add("booking_subcategory", 1, category="MATERIAL", name="Gläser und Deckel")
    for year in (2024, 2025, 2026):
        for month in range(1, 13):
            d = date(year, month, 15)
            if d > TODAY:
                break
            b_n += 1
            db.add("booking", b_n, day=d, type="EXPENSE", date=d, category=rnd.choice(["MATERIAL", "FEED", "TREATMENT", "VEHICLE", "FEES"]), subcategoryId=None,
                   amountCents=rnd.randint(3000, 40000), vatPermille=220, description=None, stockBookingId=None, notes=None)
            if month in (6, 7, 8, 9, 10, 11, 12):
                b_n += 1
                db.add("booking", b_n, day=d, type="INCOME", date=d, category="HONEY_SALES", subcategoryId=None, amountCents=rnd.randint(40000, 260000), vatPermille=40, description=None, stockBookingId=None, notes=None)
    db.con.commit()
    db.con.execute("VACUUM")
    for table, n in sorted(db.counts.items()):
        print(f"{table:22} {n}")
    db.con.close()


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
