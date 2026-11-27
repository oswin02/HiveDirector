# HiveDirector – Backlog After the MVP

As of: 2026-11-19. Status: draft. Ideas agreed for after the MVP; nothing here is specified in detail yet, except the extensions marked as taken up.

Extensions are built only after the MVP ([roadmap](roadmap.md) M0–M9) is done. The business area follows milestone M18. When an extension is taken up:

1. Answer its open questions (listed in [open questions](open-questions.md#after-the-mvp)).
2. Write a feature specification in [`02-features/`](../02-features/) with acceptance criteria, and extend the [data model](../03-domain/data-model.md) and [sync format](../04-architecture/sync-format.md).
3. Add decision records for real alternatives.
4. Add a milestone to the [roadmap](roadmap.md).

IDs (`EXT-NN`) are stable and never reused.

## Overview
| ID | Extension | Main impact |
|---|---|---|
| EXT-01 | Time tracking per person | **Taken up in M25** ([business area](../02-features/business-area.md)) |
| EXT-02 | Vehicle logbook for several vehicles and people | **Taken up in M25** ([business area](../02-features/business-area.md)) |
| EXT-03 | Treatment register for measures against varroa, with purchase receipts | **Taken up in M24** ([attachments and register](../02-features/attachments-and-register.md)) |
| EXT-04 | General calendar for events | Overlaps with reminders and the due overview; **taken up in M37** ([calendar](../02-features/calendar.md)) |
| EXT-05 | Growing degree sum (Grünland-Temperatursumme) for weather stations in South Tyrol | First feature with internet access; external data source; **planned in M39**, specification pending |
| EXT-06 | Photos per inspection | **Taken up in M24** ([attachments and register](../02-features/attachments-and-register.md)) |
| EXT-07 | Further sync providers: WebDAV/Nextcloud directly, Dropbox and OneDrive SDKs | See [requirements – later](../01-product/requirements.md#later) and [ADR 0002](../07-decisions/0002-saf-instead-of-drive-api.md) |
| EXT-08 | Templates, batch scanning and quick actions | **Taken up in M17** ([templates and quick actions](../02-features/templates-and-quick-actions.md)) |
| EXT-09 | Hive types: Dadant, Zander, nucleus box, mating nuc and own types | **Taken up in M16** ([hive types and labels](../02-features/hive-types-and-labels.md)) |
| EXT-10 | Apiary location and navigation | **Taken up in M18** ([apiary position and navigation](../02-features/apiary-location.md)), without a map |
| EXT-11 | Income and expenses (no invoices, [ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)) | **Taken up in M27** ([income and expenses](../02-features/income-and-expenses.md)) |
| EXT-12 | Material and stock | **Taken up in M27** ([material and stock](../02-features/material-and-stock.md)) |
| EXT-13 | Honey stock and sales | **Taken up in M27** ([honey stock and sales](../02-features/honey-stock-and-sales.md)) |
| EXT-14 | Evaluations | **Taken up in M27** ([evaluations](../02-features/evaluations.md)) |
| EXT-15 | Queens, breeding and pedigree | New synced record Queen with mother, origin and line; queen rearing, mating, performance testing and selection (Körung) of the Südtiroler Imkerbund, sale of queens; calculated on the device; **business area, premium; milestone M28**; part 2 **planned in M38**, waits for the Obmann |
| EXT-16 | Opt-in data pool and comparisons | Beekeepers who opt in share data for comparisons across operations; needs a server of the developer, which changes [ADR 0001](../07-decisions/0001-no-backend-file-sync.md); **premium, opt-in** |
| EXT-18 | Map of the apiaries | Placing an apiary on a map and one map of all apiaries; dropped from M18 ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)); needs a tile server decision first; **planned in M40** after M39, specification pending |
| EXT-19 | AI-assisted varroa detection on diaper images | Camera capture, image stitching, an offline detection model on the device; feeds the varroa count; overlaps with EXT-06 (photos) |
| EXT-20 | Feeding as a record of its own | New record Feeding with feed and amount; a template kind of its own, so the scan mode of TP-21 works for it; later linked to material and stock (EXT-12); **taken up in M35** ([feeding](../02-features/feeding.md)) |
| EXT-22 | Colony formation and the area Breeding | Splits, swarms caught, purchases and merges as records of their own, with the mother colony, the queen and follow-up tasks; the bottom bar gets "Bees" (colonies and apiaries) and "Breeding"; **free; taken up in M30** ([colony formation](../02-features/colony-formation.md), [ADR 0078](../07-decisions/0078-bees-and-breeding-areas-in-the-bottom-bar.md)) |
| EXT-21 | Contacts of the apiaries | Name and phone number of the owner of the land, linked to apiaries (one contact per apiary, several apiaries per contact); **free; taken up in M29** ([apiary contacts](../02-features/apiary-contacts.md)) |
| EXT-17 | Nicer labels that also advertise the app | **Taken up in M16** ([hive types and labels](../02-features/hive-types-and-labels.md)) |

## Shared Foundations
Several extensions need the same building blocks. Decide them once, before the first extension that needs them.

- **Person:** comes with M13 ([working at the apiary](../02-features/working-at-the-apiary.md)): a synced record with a name, *not* a login or account, in line with [ADR 0001](../07-decisions/0001-no-backend-file-sync.md); a device remembers "this is me". Used by tasks, inspections and treatments, later by EXT-01, EXT-02 and EXT-11.
- **Folders per area:** sync format 2 ([ADR 0032](../07-decisions/0032-sync-format-2.md)) keeps the beekeeping data, the data of each person and the business data in separate folders. EXT-01 and EXT-02 write into the person's folder, EXT-11 to EXT-14 into the business folder.
- **Premium:** the business area (EXT-01, EXT-02, EXT-11 to EXT-14) is offered as a premium subscription ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)). These extensions live in their own feature modules under the "Business" tab, so the subscription can unlock them as a whole.
- **Attachments (for EXT-03, EXT-06):** photos and PDFs are binary and do not belong in the JSON sync file. Likely approach: files in a subfolder next to the sync file, referenced by UUID and content hash from a synced record. Needs one decision record and a new `formatVersion` of the sync format.
- **Network access (for EXT-05):** the second feature that goes on the internet, after the look-up of shared Google Maps short links in M18 ([ADR 0052](../07-decisions/0052-google-maps-short-links-are-looked-up-when-shared.md)); M18 decided against a map ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)). Allowed under the "offline first" principle as long as fetched data is cached and every other feature keeps working without a connection.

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

## EXT-03 – Treatment Register
**Goal:** A complete register of the measures against varroa, including proof of purchase of the medicines used. It is a treatment register, not a register of varroa.

**Rough content:**
- Medicines with name, active ingredient, batch number, purchase date, supplier, quantity
- Purchase receipts: photo via camera or upload of an image/PDF, attached to the purchase
- Link from each treatment (existing Treatment entity) to the medicine purchase used
- Register view per year and export as PDF
- The app still never suggests withdrawal periods (see [requirements](../01-product/requirements.md#reminders)).

**Open:** bees are food-producing animals, so owners must keep records of veterinary medicines (Regulation (EU) 2019/6, Art. 108); Italy adds its own electronic records and the yearly census in the Banca Dati Apistica. Until this extension answers which format an official register needs, the app does not present its treatments as that register (AB-09).

**Affects:** data model (Medicine purchase, Attachment; Treatment gets a reference), sync format (attachments), camera/file picker, new feature module or extension of `:feature:reminders`.

## EXT-04 – General Calendar
**Goal:** A calendar showing events of the operation, e.g. association meetings, migration to other locations, queen rearing dates, and the existing due dates.

**Rough content:**
- Calendar events with title, date or date range, optional time, apiary/colony, notes, optional reminder
- Month and agenda view combining events, inspection due dates, withdrawal ends and reminders

**Affects:** data model (CalendarEvent), relationship to Reminder and the due overview, new feature module `:feature:calendar`.

Taken up on 2026-11-27 in milestone M37: see [calendar](../02-features/calendar.md) and [ADR 0098](../07-decisions/0098-calendar-shows-events-and-due-items-beside-the-tasks.md). Decided: events are a record of their own, the calendar shows them beside the calculated due items and replaces neither the tasks nor the due overview, no export to the system calendar.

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
Taken up on 2026-11-04 in milestone M17: see [templates and quick actions](../02-features/templates-and-quick-actions.md). The open questions were answered there.

## EXT-09 – Hive Types
Taken up on 2026-11-04 in milestone M16: see [hive types and labels](../02-features/hive-types-and-labels.md). The open questions were answered there.

## EXT-10 – Apiary Location and Navigation
Taken up on 2026-11-04 in milestone M18: see [apiary position and navigation](../02-features/apiary-location.md). On 2026-11-05 the map was dropped from it ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)); it continues as EXT-18.

## EXT-11 – Income, Expenses and Invoices
*Taken up in M27 on 2026-11-16 without invoices ([ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)); the spec is [income and expenses](../02-features/income-and-expenses.md).*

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
- Queen rearing: choice of the breeder colony, grafting date, starter and finisher colonies, mating nucs; the fixed development days (capping, emergence, mating flight, egg laying) as reminders
- Mating: mating station, mating at the own stand, artificial insemination; the father is a known queen, a drone colony or unknown
- Performance testing over several years with several test colonies and the traits and scales of the rules of the Südtiroler Imkerbund; selection (Körung) and its result per queen; export for the association
- Sale of queens: buyer, date, traceability from the sale back to the pedigree, invoice through EXT-11
- All calculated on the device; no data leaves it (contrast EXT-16)

**Taken up in M28** (decided 2026-11-12: the breeding is a block of its own, apart from M27). The owner breeds for the own need and for sale, with the Südtiroler Imkerbund.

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
Taken up on 2026-11-04 in milestone M16: see [hive types and labels](../02-features/hive-types-and-labels.md). The open questions were answered there.

## EXT-18 – Map of the Apiaries
**Goal:** The beekeeper places an apiary on a map and sees all apiaries on one map, instead of leaving the app for a map app.

**Rough content:**
- Place an apiary by a tap on the map, and one map of all apiaries with name, active colonies and overdue inspections per marker
- The former plan: OpenStreetMap data with MapLibre, the attribution, a tile cache of at most 100 MB ([ADR 0044](../07-decisions/0044-map-with-openstreetmap.md), the former AL-04 and AL-11 to AL-13)
- An export of all apiaries as a GPX file for a map app is a smaller alternative for the overview

**Open questions:**
- Which tile server or provider, and on which terms: the OpenStreetMap Foundation's server allows only light use by apps that identify themselves and no offline use; hosted providers and Google Maps need an account and an API key and add privacy statements ([ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md))
- A map would load data from the internet whenever it is open, where M18 only makes a single request per shared short link; the privacy note and the Play Console answers change with it

## EXT-19 – AI-assisted Varroa Detection
**Goal:** The beekeeper photographs the varroa diaper (Windel) with the phone. The app counts the fallen mites on the device and marks them on the image, so the natural mite fall per day can be recorded without counting by hand.

**Rough content (a first sketch, proposed by the owner on 2026-11-07):**
- Capture: a guided shot of 4–6 overlapping images with CameraX, with forced autofocus and the torch switched on automatically
- Stitching: the images are merged into one high-resolution image with OpenCV (Android SDK, `Stitcher` in panorama mode); memory-heavy, so it runs in a background queue and never blocks the UI
- Detection: an object-detection model (e.g. YOLOv8/YOLOv11) runs offline on the device, with TensorFlow Lite (GPU/NNAPI) or ONNX Runtime Mobile; if the stitched image is too large for the model, it is cut into tiles
- Result: the detected mites are drawn as red circles on the image; the count can feed the varroa count of an inspection
- Images are shown in Compose with Coil

**Affects:** a new feature module, native libraries (APK size), the privacy note (camera, nothing leaves the device), possibly attachments in sync (EXT-06).

## EXT-20 – Feeding
**Goal:** Feeding is recorded as a record of its own, not as a task or a note, so the beekeeper can see what each colony was fed and when, and feed many colonies in one go.

**Rough content (asked for on 2026-11-12):**
- Record Feeding with date, colony, feed (type, e.g. sugar syrup 3:2, fondant) and amount (litres or kilograms), person and notes
- A template kind "Feeding" ([templates and quick actions](../02-features/templates-and-quick-actions.md)), so it works as a quick action, for the colonies selected at an apiary (TP-20) and scanning hive after hive (TP-21), without a mode of its own
- A history of feedings on the colony detail; totals per colony and season
- Later a link to material and stock (EXT-12), where the feed is taken from the stock

Taken up on 2026-11-26 in milestone M35: see [feeding](../02-features/feeding.md) and [ADR 0097](../07-decisions/0097-feeding-as-a-record-with-a-fixed-feed-list.md). Decided: a fixed feed list with a text for the product, the unit by feed, no change of the inspection date and an optional task "Feed again", totals per calendar year.

**Affects:** data model (Feeding), sync format, templates (new kind), colony detail, the due overview (no change planned).

## EXT-21 – Contacts of the Apiaries
Taken up on 2026-11-15 in milestone M29: see [apiary contacts](../02-features/apiary-contacts.md). Proposed by the owner: he needs the name and phone number of the people who let him use their land; some have several apiaries. Decided: one contact per apiary, free of charge, name and number required.

## EXT-22 – Colony Formation and the Area Breeding
Taken up on 2026-11-19 in milestone M30: see [colony formation](../02-features/colony-formation.md). Proposed by the owner, who breeds queens: the Colonies button should make room for a place of its own for breeding, and colony formation (splits, swarms, purchases, merging) should be part of it. Queen rearing, sale of queens and the breeding value stay in EXT-15 (part 2).
