# HiveDirector – Requirements

As of: 2026-11-20. Status: binding. Source: agreed with the project owner.

This document is the binding basis for all work in the repository. If code and this document contradict each other, the document applies until it is explicitly changed.

## Technology
- Platform: native Android, Kotlin
- UI: Jetpack Compose
- Minimum version: Android 12 (API 31)
- Local storage: Room database on the device, works offline
- Offline first: every feature works without a connection, except looking up a Google Maps short link shared to the app, fetching the weather data for the growing degree sum, which keeps working with what was fetched before, and the map of the apiaries, which shows the markers without tiles when offline ([map of the apiaries](../02-features/apiary-map.md), [ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md), [growing degree sum](../02-features/growing-degree-sum.md), [ADR 0100](../07-decisions/0100-weather-data-from-the-open-data-hub-in-steps.md), [ADR 0052](../07-decisions/0052-google-maps-short-links-are-looked-up-when-shared.md)). The phone's position is taken only when the beekeeper taps for it (the map reads the last known position, only with the permission already granted, AM-01) and is never sent anywhere except in the apiary's coordinates through the user's own sync folder (AL-14, [ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)).
- Notifications: scheduled locally, without a server
- App name: HiveDirector
- Package name: de.oswaldpitscheider.hivedirector
- Signing: own keystore; keys and passwords are kept outside the repo (passwords via gradle.properties in the home directory)

## Test-Driven Development (TDD)
How these rules are applied per layer is described in the [testing strategy](../06-quality/testing-strategy.md).

- Strict cycle: red, green, refactor. Every feature starts with a failing test.
- Business logic (merge, due dates, intervals, validation, QR format, label layout): JVM unit tests.
- Room queries and migrations: Robolectric with an in-memory database. Every migration has a test against the old schema version.
- Compose UI tests: only for the MVP flows (record an inspection, create a colony, set a reminder, print labels), introduced together with the respective screen. Exceptions: the screenshot test that renders the README screenshots for every release ([ADR 0020](../07-decisions/0020-screenshots-per-release.md)), and small tests for criteria about what a screen or component shows that a ViewModel test cannot check, e.g. a colour or a title bar ([#74](https://github.com/oswin02/HiveDirector/issues/74)).
- Sync tests: against a fake file.
- Libraries: JUnit 6 (Jupiter), MockK, Turbine, kotlinx-coroutines-test, Robolectric, Compose UI testing framework, Roborazzi (screenshots only).
- A work step only counts as done when `./gradlew test` passes.

## Data Storage and Sync
- No custom backend. Sync runs via files in folders of the user's cloud storage.
- Sign-in: only the standard sign-in of the respective cloud storage, no custom accounts.
- Format: JSON, compressed with gzip, open and documented ([sync format](../04-architecture/sync-format.md)). *Changed 2026-11-02:* previously plain, human-readable JSON in one file; a large operation reached 20 MB ([ADR 0032](../07-decisions/0032-sync-format-2.md)).
- Data is split into areas with their own folders, so not everyone sees everything: the beekeeping data in a folder the whole operation shares, the trips and working hours of each person in a folder of that person, and the business data (income, expenses, customers, sales) in a folder of the management. A device connects the folders it may see.

### Merge Rules
- Every record has a fixed UUID, a modification timestamp (UTC), and a version counter that increases by one with every change.
- The higher version wins. With equal versions, the later timestamp decides. With equal counter and timestamp, the device ID decides.
- Conflict between deletion and modification: a modification after the deletion cancels the deletion. If the deletion is newer, the record stays deleted. In both cases the app shows a notice.
- Tombstones (deleted records) are kept for 180 days and then removed permanently. A device that has not synced for more than 180 days gets a notice on its next sync that data may be missing.

### Providers at Launch
- Google Drive, accessed via the Storage Access Framework (SAF). No Drive API and no custom OAuth sign-in.
- Local folder via SAF. This also covers Nextcloud and OneDrive apps that provide a folder.
- Folder selection via the system dialog. The permission is persisted.
- If the permission expires or the folder is moved, the app shows "Connection lost" and asks for a new folder. Local data remains unchanged.
- Sync when the app is opened, after every change, and manually on request.

### Later
- Nextcloud / WebDAV directly
- Dropbox and OneDrive with their own SDK integration
- Further extensions after the MVP are collected in the [backlog](../08-delivery/backlog.md).

## Reminders
- Inspection intervals configurable per colony, with a default value for the season (e.g. 7 to 14 days). Values live in the settings, not hard-coded.
- Due date: last inspection plus interval.
- Treatments are recorded with date and withdrawal period. The user enters the withdrawal period from the product label; the app does not determine it.
- From Android 12 on, the app needs the exact alarm permission. The app explains to the user why it is needed.

## Hives and QR Codes
- Every hive is identified by a QR code.
- A colony (Volk) can move to another hive (Beute). The hive keeps its QR code; the colony is reassigned.
- QR code content: a link with the hive's UUID and number, `https://hivedirector.app/h/<UUID>?n=<hive number>`, so the phone's camera opens the app (QR-01, [ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)). *Changed 2026-11-02:* previously `HD|<hive number>|<UUID>`. The format is defined centrally in the code and has unit tests for generating and parsing.
- The UUID is decisive when scanning. The hive number serves as a human-readable check.
- When a hive is created, the app generates the QR code automatically. A hive created from a label printed in advance keeps the UUID of that label.
- PDF export: a grid of labels on a plain A4 page, as many as fit for the chosen label size. The labels are cut apart, laminated with a foil margin and fixed to the hive, e.g. with thumbtacks. Label size, number per page, margins and gaps are configurable.
- Each label shows the QR code and the hive name.
- Scanning at the hive: in-app scanner using CameraX and Google ML Kit Barcode Scanning. Scanning runs on the device. This requires the camera permission, which is explained on the first scan.
- A scan opens the colony living in the scanned hive, or the hive itself if no colony lives in it ([ADR 0015](../07-decisions/0015-scan-opens-colony.md)). Labels can be printed in advance for new hive numbers; scanning such a label creates the hive with the number and UUID from the code, unless the number is already taken ([ADR 0024](../07-decisions/0024-labels-in-advance.md)). A code of a deleted hive or in a different format shows a clear notice and creates no record.

## Feature Scope (MVP)
1. Hive management: create colonies and hives, location, origin, status, QR code
2. Hive inspections: date, colony strength, brood, queen, food stores, notes per inspection
3. Honey harvest: harvest quantities per colony or extractor, date, batches
4. Reminders: local notifications for upcoming inspections or treatments
5. QR codes: generate, export as PDF label pages, scan at the hive

## Large Operations and Business (after the MVP)
Agreed with the project owner on 2026-11-02. Not released to anyone yet, so basic concepts may change without migration.

- HiveDirector serves professional operations too: 100 apiaries, 1500 hives, 1000 colonies and several people must stay fast and give an overview ([large operations](../02-features/large-operations.md)).
- Work is organised by apiary: the apiary is the start of the navigation, of planning and of work at the hives ([working at the apiary](../02-features/working-at-the-apiary.md)).
- Hives migrate between apiaries, a whole apiary or selected hives at once; every hive keeps its history of apiaries.
- People are recorded by name, without an account. Reminders become tasks that can be assigned to a person.
- A business area follows: vehicle logbook, working hours, staff and tasks, material and stock, honey stock and sales, income and expenses (no invoices, [ADR 0075](../07-decisions/0075-no-invoices-records-and-export-for-the-tax-advisor.md)), and evaluations ([backlog](../08-delivery/backlog.md)).
- Open source and views: the whole app is open source under the Apache License 2.0 and nothing is sold ([ADR 0082](../07-decisions/0082-open-source-under-apache-2.md)). A simplified view (the default) shows the beekeeping; the extended view adds the business area and the breeding functions ([ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)).

## Language
- German and English from the start
- More languages later: keep all text in resources, no hard-coded strings

## Related Documents
- [Vision](vision.md) and [Glossary](glossary.md)
- [Feature specifications](../02-features/): user stories and acceptance criteria per MVP feature
- [Data Model](../03-domain/data-model.md): entities, fields and calculated values
- [Sync Format](../04-architecture/sync-format.md): JSON file layout and the sync run
- [Architecture](../04-architecture/architecture.md): modules, layers and dependency rules
