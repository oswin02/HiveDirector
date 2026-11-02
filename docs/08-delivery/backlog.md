# HiveDirector – Backlog After the MVP

As of: 2026-11-02. Status: draft. Ideas agreed for after the MVP; nothing here is specified in detail yet.

Extensions are built only after the MVP ([roadmap](roadmap.md) M0–M9) is done. The business area follows the milestones for large operations (M12–M14). When an extension is taken up:

1. Answer its open questions (listed in [open questions](open-questions.md#after-the-mvp)).
2. Write a feature specification in [`02-features/`](../02-features/) with acceptance criteria, and extend the [data model](../03-domain/data-model.md) and [sync format](../04-architecture/sync-format.md).
3. Add decision records for real alternatives.
4. Add a milestone to the [roadmap](roadmap.md).

IDs (`EXT-NN`) are stable and never reused.

## Overview
| ID | Extension | Main impact |
|---|---|---|
| EXT-01 | Time tracking per person | New records; uses Person (M13); each person sees only their own; **business area, premium** |
| EXT-02 | Vehicle logbook for several vehicles and people | New entities Vehicle and Trip; uses Person (M13) and apiaries; each person sees only their own; **business area, premium** |
| EXT-03 | Varroa treatment register with purchase receipts | Extends Treatment; binary attachments in sync |
| EXT-04 | General calendar for events | Overlaps with reminders and the due overview |
| EXT-05 | Growing degree sum (Grünland-Temperatursumme) for weather stations in South Tyrol | First feature with internet access; external data source |
| EXT-06 | Photos per inspection | Binary attachments in sync |
| EXT-07 | Further sync providers: WebDAV/Nextcloud directly, Dropbox and OneDrive SDKs | See [requirements – later](../01-product/requirements.md#later) and [ADR 0002](../07-decisions/0002-saf-instead-of-drive-api.md) |
| EXT-08 | Templates, batch scanning and quick actions | New synced record Template; uses the scanner (M7). Batch scanning to pick colonies and actions for many colonies at once are part of M13 ([working at the apiary](../02-features/working-at-the-apiary.md)); templates and quick actions stay here |
| EXT-09 | Hive types: Dadant, Zander, nucleus box, mating nuc and own types | New field or record for the hive type; filters and labels |
| EXT-10 | Apiary location and navigation | GPS position, map, navigation to the apiary; the history of apiaries per hive comes with M13 |
| EXT-11 | Income, expenses and invoices | New records Booking and Invoice; receipts as attachments; business folder; **business area, premium** |
| EXT-12 | Material and stock | New records Item and stock booking; **business area, premium** |
| EXT-13 | Honey stock and sales | Uses harvest batches; new records Product, Sale, Customer; feeds EXT-11; **business area, premium** |
| EXT-14 | Evaluations | Key figures per apiary, colony and year from existing records; **business area, premium** |
| EXT-15 | Queens, breeding and pedigree | New synced record Queen with mother, origin and line; performance per line; calculated on the device; **business area, premium** |
| EXT-16 | Opt-in data pool and comparisons | Beekeepers who opt in share data for comparisons across operations; needs a server of the developer, which changes [ADR 0001](../07-decisions/0001-no-backend-file-sync.md); **premium, opt-in** |
| EXT-17 | Nicer labels that also advertise the app | Label layout and PDF (M7, QR-10–QR-19); the QR link already leads to `hivedirector.app` (ADR 0038) |

## Shared Foundations
Several extensions need the same building blocks. Decide them once, before the first extension that needs them.

- **Person:** comes with M13 ([working at the apiary](../02-features/working-at-the-apiary.md)): a synced record with a name, *not* a login or account, in line with [ADR 0001](../07-decisions/0001-no-backend-file-sync.md); a device remembers "this is me". Used by tasks, inspections and treatments, later by EXT-01, EXT-02 and EXT-11.
- **Folders per area:** sync format 2 ([ADR 0032](../07-decisions/0032-sync-format-2.md)) keeps the beekeeping data, the data of each person and the business data in separate folders. EXT-01 and EXT-02 write into the person's folder, EXT-11 to EXT-14 into the business folder.
- **Premium:** the business area (EXT-01, EXT-02, EXT-11 to EXT-14) is offered as a premium subscription ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)). These extensions live in their own feature modules under the "Business" tab, so the subscription can unlock them as a whole.
- **Attachments (for EXT-03, EXT-06):** photos and PDFs are binary and do not belong in the JSON sync file. Likely approach: files in a subfolder next to the sync file, referenced by UUID and content hash from a synced record. Needs one decision record and a new `formatVersion` of the sync format.
- **Network access (for EXT-05):** the first feature that needs the internet permission. Allowed under the "offline first" principle as long as fetched data is cached and every other feature keeps working without a connection.

## EXT-01 – Time Tracking per Person
**Goal:** Record working time per person, e.g. for inspections, harvest, treatments or general work, to see the effort per apiary, colony or season.

**Rough content:**
- Time entries with person, date, start/end or duration, activity type, optional apiary or colony, notes
- Optionally start/stop timer at the hive
- Totals per person, activity, apiary and period; CSV export

**Affects:** data model (Person, TimeEntry), sync format, new feature module `:feature:time`.

## EXT-02 – Vehicle Logbook
**Goal:** A logbook for several vehicles used by several people, e.g. trips to apiaries.

**Rough content:**
- Vehicles (name, licence plate)
- Trips with vehicle, driver (Person), date, start and end odometer reading or distance, start and destination (apiary or free text), purpose
- Totals per vehicle, person and period; CSV/PDF export

**Affects:** data model (Vehicle, Trip, Person), sync format, new feature module `:feature:logbook`.

## EXT-03 – Varroa Treatment Register
**Goal:** A complete register of varroa treatments, including proof of purchase of the medicines used.

**Rough content:**
- Medicines with name, active ingredient, batch number, purchase date, supplier, quantity
- Purchase receipts: photo via camera or upload of an image/PDF, attached to the purchase
- Link from each treatment (existing Treatment entity) to the medicine purchase used
- Register view per year and export as PDF
- The app still never suggests withdrawal periods (see [requirements](../01-product/requirements.md#reminders)).

**Affects:** data model (Medicine purchase, Attachment; Treatment gets a reference), sync format (attachments), camera/file picker, new feature module or extension of `:feature:reminders`.

## EXT-04 – General Calendar
**Goal:** A calendar showing events of the operation, e.g. association meetings, migration to other locations, queen rearing dates, and the existing due dates.

**Rough content:**
- Calendar events with title, date or date range, optional time, apiary/colony, notes, optional reminder
- Month and agenda view combining events, inspection due dates, withdrawal ends and reminders

**Affects:** data model (CalendarEvent), relationship to Reminder and the due overview, new feature module `:feature:calendar`.

## EXT-05 – Growing Degree Sum for South Tyrol
**Goal:** Show the Grünland-Temperatursumme for selected weather stations in South Tyrol, as an indicator for vegetation and flowering start in spring.

**Rough content:**
- The user selects one or more weather stations
- The app fetches daily mean temperatures, caches them on the device and calculates the sum since 1 January
- Display of the current sum, its course over the year and the date when the threshold is reached, optionally compared with previous years
- The calculation is a pure function in `:core:model` with JVM unit tests

**Assumed calculation (to be confirmed):** sum of positive daily mean temperatures from 1 January; January values × 0.5, February × 0.75, from March × 1. A sum of 200 °C marks the start of the vegetation period.

**Affects:** network access and internet permission, external data source, device-local cache (not synced), new feature module `:feature:weather`.

## EXT-08 – Templates, Batch Scanning and Quick Actions
**Goal:** Recurring work on many colonies takes few taps: a prepared action is applied to one colony after another by scanning their hives, and the frequent actions are one tap away on the colony page.

**Rough content:**
- Templates for recurring actions, e.g. a treatment ("oxalic acid trickled, 50 ml"), feeding ("5 l syrup"), a reminder ("add honey super in 7 days") or a short inspection with preset values
- Batch scanning: pick a template, then scan hive after hive; each scan applies the action to the colony living in that hive, with feedback after every scan and a summary at the end
- Quick actions: the frequent templates as buttons on the colony page, next to "Record inspection"; one tap creates the record
- Records created from a template are ordinary records; editing or deleting a template does not change them

**Affects:** data model and sync format (Template), the scanner and scan result handling (M7, [ADR 0015](../07-decisions/0015-scan-opens-colony.md)), the colony detail, and the rule that the app never pre-fills withdrawal days (RM-11). Possibly a new feature module `:feature:templates`.

## EXT-09 – Hive Types
**Goal:** Every hive has a type, so the beekeeper sees at a glance what box a colony lives in.

**Rough content:**
- Predefined types such as Dadant, Zander, Deutsch Normalmaß, Langstroth, nucleus box (Ablegerkästchen) and mating nuc (Begattungskästchen)
- Own types defined by the beekeeper, e.g. a local box size
- Type shown on the hive and in the hive list, usable as a filter; possibly printed on the label

**Affects:** data model and sync format (type on Hive; own types as a synced list or record), hive edit and list, possibly labels (M7).

## EXT-10 – Apiary Location and Navigation
**Goal:** The beekeeper records where an apiary is without typing coordinates, and gets there with one tap.

**Rough content:**
- Take the current position from GPS as the apiary's coordinates, e.g. while standing at the apiary
- Place the apiary on a map, or move its marker there
- One tap starts navigation to the apiary in the map app the beekeeper prefers, through a standard geo link, so any installed map app can handle it
- Possibly a map of all apiaries (out of scope for the MVP, see [hive management](../02-features/hive-management.md))

**Affects:** apiary edit and detail (coordinates exist already, HM-01 to HM-04), location permission and its explanation, a map library or map tiles (network access, licence, possibly an API key), privacy note for the location.

## EXT-11 – Income, Expenses and Invoices
**Goal:** The management keeps the operation's books in the app: what came in, what went out, with receipts, and writes invoices.

**Rough content:**
- Bookings with date, amount, category, optional apiary, vehicle or harvest batch, notes, and a receipt as photo or PDF
- Invoices to customers with consecutive numbers and VAT, as PDF, and electronically where required (see [open questions](open-questions.md#business))
- Year overview per category; export for the tax advisor

**Affects:** business folder (sync format 2), attachments, data model (Booking, Invoice, Customer shared with EXT-13), new feature module `:feature:finance`.

## EXT-12 – Material and Stock
**Goal:** The operation knows what material it has and when to reorder.

**Rough content:**
- Items such as jars, lids, labels, frames, foundation, feed and treatment products, with unit and minimum stock
- Stock bookings in and out, optionally linked to apiaries, treatments or fillings
- A hint when an item falls below its minimum stock

**Affects:** business folder, data model (Item, StockBooking), new feature module `:feature:stock`.

## EXT-13 – Honey Stock and Sales
**Goal:** From the harvest batch to the sold jar: how much honey of which batch is left, and who bought what.

**Rough content:**
- Stock per harvest batch in kg; filling into jars of different sizes
- Products with price; sales to customers or retailers, which can become an invoice (EXT-11)
- Traceability: which batch went to which customer

**Affects:** harvest (M6), business folder, data model (Product, Filling, Sale, Customer), new feature module `:feature:sales`.

## EXT-14 – Evaluations
**Goal:** Key figures for decisions: which apiary pays off, how many colonies were lost, what a kilogram of honey costs.

**Rough content:**
- Yield per colony, apiary and year; winter losses; treatments per year; working hours and costs per apiary (with EXT-01, EXT-11)
- Tables, simple charts and export

**Affects:** read-only views on existing records, new feature module `:feature:evaluations`.

## EXT-15 – Queens, Breeding and Pedigree
**Goal:** The beekeeper follows each queen and her line: where she came from, which daughters she gave, and how her colonies perform, to breed from the best.

**Rough content:**
- The queen as a record of her own: year, marking (HM-23), mother queen, origin (own rearing, breeder, mating station), line, notes; the colony shows its current queen and its queen history
- Pedigree of a queen over several generations
- Performance per queen and per line, from the colonies' records: yield, strength, gentleness, swarming, winter survival, treatments
- All calculated on the device; no data leaves it (contrast EXT-16)

**Affects:** data model and sync format (Queen; Colony references its queen; queen changes as history), inspections (traits such as gentleness), new feature module `:feature:queens`. Premium as part of the business area ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## EXT-16 – Opt-in Data Pool and Comparisons
**Goal:** Beekeepers who want it share their data and get comparisons in return that no single operation can compute: their yields and losses against their region, the varroa pressure around them, which lines do well at their altitude.

**Rough content:**
- An explicit, revocable opt-in in the app, with a clear statement of what is shared; nothing is shared without it
- The shared data is reduced before it leaves the device: no names, coarse locations (e.g. region and altitude band), no content of notes
- A server of the developer collects the data, computes the comparisons and returns them; a beekeeper can have their data deleted
- Comparisons are only shown when enough operations of a region take part, so no single operation can be recognised

**Affects:** the guiding principle "your data stays yours" and [ADR 0001](../07-decisions/0001-no-backend-file-sync.md) (no backend): needs a decision record, a server, network access, a new privacy policy and Play Console answers, and a legal check (GDPR consent and deletion). Premium and opt-in.

## EXT-17 – Nicer Labels That Also Advertise the App
**Goal:** The labels look good on the hive and make other beekeepers curious: whoever sees or scans one learns that it is HiveDirector and where to get it.

**Rough content:**
- A designed label instead of the plain grid: the app's colours or icon, the hive number and name set clearly, still readable and scannable with gloves and in the sun
- A short line such as "Managed with HiveDirector" or the address `hivedirector.app` on the label
- The website shows visitors without the app what HiveDirector is and links to Google Play

**Affects:** label layout and PDF in `:feature:labels`, the label page layout settings (QR-11, QR-14, QR-17), the website.
