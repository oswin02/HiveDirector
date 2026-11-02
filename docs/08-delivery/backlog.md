# HiveDirector – Backlog After the MVP

As of: 2026-11-02. Status: draft. Ideas agreed for after the MVP; nothing here is specified in detail yet.

Extensions are built only after the MVP ([roadmap](roadmap.md) M0–M9) is done. When an extension is taken up:

1. Answer its open questions (listed in [open questions](open-questions.md#after-the-mvp)).
2. Write a feature specification in [`02-features/`](../02-features/) with acceptance criteria, and extend the [data model](../03-domain/data-model.md) and [sync format](../04-architecture/sync-format.md).
3. Add decision records for real alternatives.
4. Add a milestone to the [roadmap](roadmap.md).

IDs (`EXT-NN`) are stable and never reused.

## Overview
| ID | Extension | Main impact |
|---|---|---|
| EXT-01 | Time tracking per person | New entity Person; new records |
| EXT-02 | Vehicle logbook for several vehicles and people | New entities Vehicle and Trip; uses Person |
| EXT-03 | Varroa treatment register with purchase receipts | Extends Treatment; binary attachments in sync |
| EXT-04 | General calendar for events | Overlaps with reminders and the due overview |
| EXT-05 | Growing degree sum (Grünland-Temperatursumme) for weather stations in South Tyrol | First feature with internet access; external data source |
| EXT-06 | Photos per inspection | Binary attachments in sync |
| EXT-07 | Further sync providers: WebDAV/Nextcloud directly, Dropbox and OneDrive SDKs | See [requirements – later](../01-product/requirements.md#later) and [ADR 0002](../07-decisions/0002-saf-instead-of-drive-api.md) |
| EXT-08 | Templates, batch scanning and quick actions | New synced record Template; uses the scanner (M7) |
| EXT-09 | Hive types: Dadant, Zander, nucleus box, mating nuc and own types | New field or record for the hive type; filters and labels |
| EXT-10 | Apiary location and navigation | GPS position, map, navigation to the apiary |

## Shared Foundations
Several extensions need the same building blocks. Decide them once, before the first extension that needs them.

- **Person (for EXT-01, EXT-02, possibly EXT-03):** a synced record with a name, *not* a login or account, in line with [ADR 0001](../07-decisions/0001-no-backend-file-sync.md). Optionally, a device can remember "this is me" as a device-local setting, so new records are pre-filled with that person. Fits the multi-person usage assumed in [ADR 0003](../07-decisions/0003-merge-by-version-counter.md).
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
