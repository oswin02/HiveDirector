package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import java.time.LocalTime
import java.time.DayOfWeek
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Fixed records of every kind, matching the example file of the current format (`sync/format-v<FORMAT_VERSION>.json`). */
object SyncFixtures {
    val DEVICE_A: UUID = UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f")
    val DEVICE_B: UUID = UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f")
    val AT: Instant = Instant.parse("2026-10-19T16:02:11.123Z")

    fun id(n: Int): UUID = UUID.fromString("00000000-0000-4000-8000-%012d".format(n))

    fun meta(n: Int, version: Int = 1, at: Instant = AT, by: UUID = DEVICE_A, deletedAt: Instant? = null) =
        RecordMeta(id(n), version, at, by, deletedAt)

    /** Format 12 (AC-01): the owner of the land under [apiary]. */
    val contact = Contact(meta(36), "Anna Huber", "+39 0471 123456", "Wiese hinter dem Hof")
    val apiary = Apiary(meta(1), "Linde", "Hang über dem Dorf", 46.6714, 11.1528, null, contactId = contact.meta.id)
    /** Format 3: the hive's apiary is in [stay] (WA-11). */
    val hive = Hive(meta(2), HiveNumber("V-2026-014"), "Linden 3", null, HiveStatus.ACTIVE, null, type = HiveType.DADANT)
    val ownType = OwnHiveType(meta(14), "Warré", LabelColour.OLIVE, removalAllowed = false, combWeight = Grams(1_800), prefix = "W-", labelSize = LabelSize(50, 55))
    /** Format 6 (HT-11): the changes of a predefined type. */
    val typeSetting = HiveTypeSetting(meta(18), HiveType.DADANT, "Dadant 12", LabelColour.TEAL, removalAllowed = true, combWeight = Grams(2_250), prefix = "D-", labelSize = LabelSize(70, 75))
    val typedHive = Hive(meta(15), HiveNumber("V-2026-015"), null, null, HiveStatus.ACTIVE, null, ownTypeId = ownType.meta.id)
    val colony = Colony(
        meta(3), "Akazie", ColonyOrigin.SWARM, "Schwarm vom Nachbarn",
        ColonyStatus.ACTIVE, 9, "sanft", BreedingExclusion.CHALKBROOD, LocalDate.of(2026, 11, 20),
    )
    val placement = ColonyPlacement(meta(4), colony.meta.id, hive.meta.id, LocalDate.of(2026, 5, 1), null)
    val stay = HiveStay(meta(13), hive.meta.id, apiary.meta.id, LocalDate.of(2026, 4, 1), null)
    val person = Person(meta(11), "Hans", active = true)
    val inspection = Inspection(
        meta(5), colony.meta.id, hive.meta.id, LocalDate.of(2026, 6, 1), Scale1to5(4), 7, true, true, false,
        null, QueenCells.PLAY_CUPS, false, Scale1to5(3), null, personId = person.meta.id,
        gentleness = TraitScore(7), calmness = TraitScore(6), swarmTendency = TraitScore(8),
    )
    val treatment = Treatment(
        meta(6), colony.meta.id, LocalDate.of(2026, 7, 20), LocalDate.of(2026, 7, 24), "Oxalsäure", "50 ml", 0, null,
        personId = person.meta.id, purchaseId = id(25),
    )
    val batch = HarvestBatch(
        meta(7), "2026-07-A", LocalDate.of(2026, 7, 1), "Anna", "Blüte", null, containerId = id(21), emptiedOn = LocalDate.of(2026, 7, 20),
        qualityClass = QualityClass.HEATHER, qualityMark = true,
    )
    /** Format 6 (HV-26): a container of honey. */
    val container = HarvestContainer(meta(21), "Eimer 1", typeId = id(22))
    /** Format 7 (HV-28): a kind of container with its prefix and label size. */
    val containerType = ContainerType(meta(22), "Eimer", "EI-", LabelSize(45, 50))
    val entry = HarvestEntry(meta(8), batch.meta.id, colony.meta.id, Grams(12_500))
    val task = Task(meta(9), colony.meta.id, LocalDate.of(2026, 8, 1), "Honigraum", null, AT, personId = person.meta.id)
    val apiaryTask = Task(meta(12), null, LocalDate.of(2026, 8, 2), "Durchsicht", null, null, apiaryId = apiary.meta.id)

    /** Format 8 (HV-30): a task of a container. */
    val containerTask = Task(meta(24), null, LocalDate.of(2026, 8, 3), "Rühren", null, null, containerId = id(21))

    /** Format 9 (TR-01): a purchase of a medicine, with a receipt. */
    val purchase = MedicinePurchase(
        meta(25), "Oxalsäure 3,5 %", "Oxalsäure-Dihydrat", "B-2026-17", LocalDate.of(2026, 7, 1), "Imkereibedarf Huber", "2 × 1 l", null,
    )
    /** Format 9 (PH-01): a photo of the inspection. */
    val photo = Attachment(
        meta(26), inspectionId = inspection.meta.id, purchaseId = null, kind = AttachmentKind.PHOTO,
        hash = "a".repeat(64), mimeType = "image/jpeg", sizeBytes = 412_000, fileName = null, position = 0,
    )
    /** Format 9 (TR-02): a receipt of the purchase. */
    val receipt = Attachment(
        meta(27), inspectionId = null, purchaseId = purchase.meta.id, kind = AttachmentKind.RECEIPT,
        hash = "b".repeat(64), mimeType = "application/pdf", sizeBytes = 88_000, fileName = "rechnung.pdf", position = 0,
    )

    /** Format 10 (VL-01): a vehicle, in the beekeeping file. */
    val vehicle = Vehicle(meta(28), "Transporter", "BZ 123 AB", active = true)
    /** Format 10 (TT-01): working time of [person], in the person file. */
    val timeEntry = TimeEntry(meta(29), person.meta.id, LocalDate.of(2026, 8, 1), 135, ActivityType.INSPECTION, apiary.meta.id, null, "Honigraum", createdBy = DEVICE_B)
    /** Format 10 (VL-02): a trip of [person] with the [vehicle]. */
    val trip = Trip(
        meta(30), person.meta.id, vehicle.meta.id, LocalDate.of(2026, 8, 1), 42, 10_000, 10_042, apiary.meta.id, null, null, "Lager", "Honigraum",
    )

    /** Format 6 (HV-12): one removal in combs, with an estimate. */
    val removal = HarvestRemoval(
        meta(19), colony.meta.id, LocalDate.of(2026, 7, 10), combs = 6, amount = Grams(13_500), amountEntered = false,
        honeyType = "Linde", personId = person.meta.id,
    )
    /** Format 6 (HV-22): one extraction of the batch, with the removal that went into it. */
    val extraction = HarvestExtraction(meta(20), batch.meta.id, LocalDate.of(2026, 7, 12), person.meta.id, Grams(38_500), waterMilli = 17_250)

    /** Format 11 (HQ-03): a lab analysis of the batch, with a lab report (HQ-06). */
    val analysis = HarvestAnalysis(
        meta(31), batch.meta.id, LocalDate.of(2026, 9, 15), "Labor Laimburg", waterMilli = 17_400, hmfMilli = 4_500, diastaseMilli = 21_000,
        sugarSumMilli = 71_300, sucroseMilli = 800, insolubleMilli = 12, freeAcidsMilli = 18_000, conductivityMilli = 350, notes = "Probe aus Eimer 1",
    )
    /** Format 11 (HQ-07): honey of the batch filled into jars. */
    /** Format 13 (ST-01, ST-05): an item of the stock and a booking of it, in the beekeeping file. */
    val stockItem = StockItem(meta(37), "Glas 500 g", StockKind.JARS, StockUnit.PIECE, minimumMilli = 100_000, place = "Keller, Regal 2", notes = "mit Deckel")
    /** Format 14 (QN-01, QN-10): a queen with every field, her mother from outside, heading the colony. */
    val queen = Queen(
        meta(39), "BZ 12-2025", 2025, marked = true, clipped = false, breed = QueenBreed.CARNICA, line = "Troiseck", origin = QueenOrigin.OWN_REARING,
        status = QueenStatus.ACTIVE, statusDate = LocalDate.of(2025, 6, 1), motherId = null, motherText = "Zucht Huber 2023",
        father = QueenFather.DRONE_COLONY, fatherQueenId = id(41), fatherText = null, mating = QueenMating.MATING_STATION,
        matingPlace = "Kaltenbrunn", matingDate = LocalDate.of(2025, 6, 20), notes = "sanft",
    )
    val queenAssignment = QueenAssignment(meta(40), colony.meta.id, queen.meta.id, LocalDate.of(2026, 5, 1), null)
    /** Format 15 (BT-09, BT-10): a needle test and a powdered sugar test of the colony. */
    val needleTest = NeedleTest(meta(42), colony.meta.id, LocalDate.of(2026, 7, 2), 100, 87)
    val sugarTest = SugarTest(meta(43), colony.meta.id, LocalDate.of(2026, 7, 3), 1524, 830, 5)
    /** Format 17 (BT-06): the assessment of the colony for 2025. */
    val breedingAssessment = BreedingAssessment(meta(44), colony.meta.id, 2025, TraitScore(7), TraitScore(5), 9, 7)
    /** Format 18 (KO-01): a Körung result of the queen. */
    val koerungResult = KoerungResult(
        meta(45), queen.meta.id, LocalDate.of(2026, 9, 10), KoerungKind.FULL, workers = 50, drones = 25,
        cubitalIndexHundredths = 235, hantelIndexHundredths = 410, discoidalShiftHundredths = -35,
        counts = mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15, KoerungCount.FELT_EQUAL to 20),
    )
    val stockBooking = StockBooking(meta(38), stockItem.meta.id, LocalDate.of(2026, 7, 1), 240_000, StockReason.PURCHASE, "Lieferung")
    val filling = HarvestFilling(
        meta(33), batch.meta.id, LocalDate.of(2026, 7, 20), 40, 1001, 1040, 500, "Etiketten von der EOS",
        jarItemId = stockItem.meta.id,
    )
    /** Format 11 (HQ-09): honey of the batch warmed to make it liquid again. */
    val liquefaction = HarvestLiquefaction(meta(34), batch.meta.id, LocalDate.of(2026, 8, 5), 38, "Auftaugerät A", 45, "langsam")
    /** Format 11 (HQ-13): a cleaning of the extraction room. */
    val cleaning = HarvestCleaning(
        meta(35), LocalDate.of(2026, 7, 12), setOf(CleaningItem.ROOM, CleaningItem.EQUIPMENT), setOf(CleaningCheck.RUST, CleaningCheck.LIDS), "Geschirrspülmittel",
        person.meta.id, "nach dem Schleudern",
    )
    val labReport = Attachment(
        meta(32), inspectionId = null, purchaseId = null, kind = AttachmentKind.LAB_REPORT,
        hash = "c".repeat(64), mimeType = "application/pdf", sizeBytes = 120_000, fileName = "analyse.pdf", position = 0, analysisId = analysis.meta.id,
    )
    /** Format 20 (CF-09): the colony was formed as a brood split of another colony, with a given queen. */
    val colonyFormation = ColonyFormation(
        meta(49), colony.meta.id, FormationKind.BROOD_SPLIT, LocalDate.of(2026, 5, 20), motherColonyId = id(99), broodFrames = 3, foodFrames = 2,
        queenGiven = QueenGiven.QUEEN, queenId = queen.meta.id, source = null, notes = "Brutableger",
    )
    /** Format 19 (KO-05): the Körung report of the Körung result. */
    val koerungPaper = Attachment(
        meta(48), inspectionId = null, purchaseId = null, kind = AttachmentKind.KOERUNG_PAPER,
        hash = "e".repeat(64), mimeType = "application/pdf", sizeBytes = 80_000, fileName = "koerung.pdf", position = 0, koerungId = koerungResult.meta.id,
    )
    /** Format 5 (TP-01): one template of every kind. */
    val treatmentTemplate = Template(
        meta(16), "Oxalsäure träufeln", 0, quickAction = true,
        TemplateContent.Treatment("Oxalsäure", "50 ml", lengthDays = null, withdrawalDays = 0, notes = null),
    )
    val inspectionTemplate = Template(
        meta(17), "Kurze Durchsicht", 1, quickAction = false,
        TemplateContent.Inspection(strength = Scale1to5(4), eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE, gentleness = TraitScore(8)),
    )
    val taskTemplate = Template(
        meta(18), "Honigraum geben", 2, quickAction = false,
        TemplateContent.Task("Honigraum geben", dueInDays = 7, personId = person.meta.id, notes = "zwei Rähmchen"),
    )

    /** A tombstone as it arrives from the file: common fields only. */
    val tombstone = SyncItem.Tombstone(RecordKind.HIVE, meta(10, version = 4, deletedAt = AT))

    /** Format 22 (CB-02): combs and boxes given and taken at the colony. */
    val combChange = CombChange(
        meta(50), colony.meta.id, hive.meta.id, LocalDate.of(2026, 6, 10), CombChanges(foundation = 2, droneFrames = 1, honeySupers = 1),
        droneBroodCut = true, personId = person.meta.id, notes = "Honigraum aufgesetzt",
    )

    /** Format 26 (FD-04): a feeding of the colony, and a feeding template (FD-12). */
    val feeding = Feeding(
        meta(51), colony.meta.id, hive.meta.id, LocalDate.of(2026, 9, 1), FeedKind.SYRUP_3_2, FeedUnit.LITRE,
        product = "Apiinvert", amountMilli = 5_000, personId = person.meta.id, notes = "Einfütterung",
    )
    val feedingTemplate = Template(
        meta(52), "Futterteig 2 kg", 3, quickAction = true,
        TemplateContent.Feeding(FeedKind.FONDANT, null, "Apifonda", 2_000, notes = null),
    )

    /** Format 27 (CA-01): an event of the apiary, and one of the colony over several days. */
    val calendarEvent = CalendarEvent(
        meta(53), "Vereinsversammlung", LocalDate.of(2027, 3, 12), null, LocalTime.of(20, 0), apiary.meta.id, null, "Gasthof",
    )
    val colonyEvent = CalendarEvent(meta(54), "Wanderung", LocalDate.of(2027, 6, 10), LocalDate.of(2027, 6, 30), null, null, colony.meta.id, null)

    /** Format 28 (RS-23): a mating station with every field. */
    val matingStation = MatingStation(
        meta(55), "Kaltenbrunn", "B-07", "BZ 3-2026", "Troiseck", LocalDate.of(2027, 5, 15), LocalDate.of(2027, 7, 31),
        listOf(WeeklyOpening(DayOfWeek.SATURDAY, LocalTime.of(7, 0), LocalTime.of(9, 0)), WeeklyOpening(DayOfWeek.WEDNESDAY, LocalTime.of(18, 0), LocalTime.of(19, 30))),
        listOf(OpeningDate(LocalDate.of(2027, 6, 3), LocalTime.of(17, 0), LocalTime.of(18, 30))),
        "Parkplatz bei der Kirche", 800, "Max Muster", "0471 000000", "Nur angemeldete Kästchen",
    )

    /** Format 28 (RS-01, RS-05, RS-27): a series with every field, with the station and one step changed. */
    val rearingSeries = RearingSeries(
        meta(56), "2027-1", LocalDate.of(2027, 5, 20), breederQueenId = queen.meta.id, breederText = null,
        starterColonyId = colony.meta.id, finisherColonyId = colony.meta.id, grafted = 30, accepted = 24, capped = 20, hatched = 18, laying = null,
        steps = RearingStep.table().map { if (it.step == RearingStep.TO_STATION) it.copy(day = 16, on = true) else it },
        matingStationId = matingStation.meta.id, matingStationName = "Kaltenbrunn", droneColony = "BZ 3-2026", cancelledDate = LocalDate.of(2027, 6, 1), notes = "erste Serie",
    )

    /** Format 28 (RS-14): a mating nuc of the series in a hive, laying, with its queen. */
    val rearingCell = RearingCell(
        meta(57), rearingSeries.meta.id, hiveId = hive.meta.id, label = null, givenDate = LocalDate.of(2027, 5, 30), outcome = RearingOutcome.LAYING,
        queenId = id(59),
    )

    /** Format 28 (RS-06): a task of a step of the series. */
    val rearingTask = Task(
        meta(58), colony.meta.id, LocalDate.of(2027, 5, 19), "Anbrüter vorbereiten", null, null,
        rearingSeriesId = rearingSeries.meta.id, rearingStep = RearingStep.STARTER_PREPARE,
    )

    /** Format 28 (RS-17): a queen made from the series. */
    val rearedQueen = Queen(meta(59), year = 2027, origin = QueenOrigin.OWN_REARING, motherId = queen.meta.id, rearingSeriesId = rearingSeries.meta.id)

    /** Format 28 (RS-32): a colony formed with a queen cell of the series. */
    val cellFormation = ColonyFormation(
        meta(60), colony.meta.id, FormationKind.FLYING_SPLIT, LocalDate.of(2027, 5, 31), motherColonyId = id(99), queenGiven = QueenGiven.CELL,
        rearingSeriesId = rearingSeries.meta.id,
    )

    val allRecords = listOf(
        apiary, hive, typedHive, colony, placement, stay, inspection, treatment, batch, entry, person, task, apiaryTask, containerTask, rearingTask, calendarEvent, colonyEvent,
        matingStation, rearingSeries, rearingCell, ownType,
        treatmentTemplate, inspectionTemplate, taskTemplate, feedingTemplate, typeSetting, removal, extraction, container, containerType, photo, receipt, labReport, koerungPaper, purchase, vehicle, analysis, filling, liquefaction, cleaning, contact,
        stockItem, stockBooking, queen, rearedQueen, queenAssignment, needleTest, sugarTest, breedingAssessment, koerungResult, colonyFormation, cellFormation,
        combChange, feeding,
    )

    val file = SyncFile(
        writtenAt = AT,
        writtenBy = DEVICE_A,
        devices = mapOf(DEVICE_A to AT, DEVICE_B to Instant.parse("2026-10-01T06:00:00Z")),
        // In file order: by kind, then by id.
        items = allRecords.map { SyncItem.Live(it) }.let { it.take(2) + tombstone + it.drop(2) },
    )

    /** Format 13 (BU-11): the records of the business file. */
    val subcategory = BookingSubcategory(meta(40), BookingCategory.MATERIAL, "Gläser")
    val booking = Booking(
        meta(41), BookingType.EXPENSE, LocalDate.of(2026, 7, 1), BookingCategory.MATERIAL, subcategory.meta.id, 12_000, 220, "Imkereibedarf Huber",
        stockBooking.meta.id, "240 Gläser",
    )
    val product = Product(meta(42), "Blütenhonig 500 g", "Blütenhonig", 500, 800, 650)
    val customer = Customer(meta(43), "Hofladen Brixen", retailer = true, phone = "0472 123456", address = "Domplatz 1, Brixen", notes = "liefern am Freitag")
    val sale = Sale(meta(44), LocalDate.of(2026, 8, 1), customer.meta.id, "bar bezahlt")
    val saleLine = SaleLine(meta(45), sale.meta.id, product.meta.id, batch.meta.id, 500, 24, null, 650, 100)
    val correction = HoneyCorrection(meta(46), batch.meta.id, LocalDate.of(2026, 8, 2), 500, 2, null, HoneyCorrectionReason.BREAKAGE, "heruntergefallen")
    val bookingReceipt = Attachment(
        meta(47), inspectionId = null, purchaseId = null, kind = AttachmentKind.RECEIPT,
        hash = "d".repeat(64), mimeType = "image/jpeg", sizeBytes = 90_000, fileName = null, position = 0, bookingId = booking.meta.id,
    )

    val businessFile = SyncFile(
        writtenAt = AT,
        writtenBy = DEVICE_A,
        devices = mapOf(DEVICE_A to AT),
        items = listOf(subcategory, booking, product, customer, sale, saleLine, correction, bookingReceipt).map { SyncItem.Live(it) },
        area = SyncArea.Business,
    )

    /** BU-04: the file of one person, in its own folder. */
    val personFile = SyncFile(
        writtenAt = AT,
        writtenBy = DEVICE_A,
        devices = mapOf(DEVICE_A to AT),
        items = listOf(timeEntry, trip).map { SyncItem.Live(it) },
        area = SyncArea.Person(person.meta.id),
    )
}
