# HiveDirector – Architecture

As of: 2026-11-29. Status: binding for goals, modules and dependency rules (decisions: [ADR 0005](../07-decisions/0005-multi-module-clean-architecture.md), [ADR 0007](../07-decisions/0007-feature-modules-from-the-start.md)). Layers and key components are a draft: names may change while building, the responsibilities may not.

## Goals
- Business logic is plain Kotlin and testable on the JVM, without an emulator.
- Android-specific code (Room, SAF, notifications, camera, PDF) sits at the edges, behind interfaces.
- Dependencies point inwards only: features → data → model, never the other way.
- The structure can be refactored freely as long as these rules hold.

## Modules
| Module | Gradle plugins | Kind | Contents | State |
|---|---|---|---|---|
| `:app` | `hivedirector.android.application`, `.android.compose`, `.hilt` | Android app | Entry point, Hilt setup, top-level navigation (bottom bar or navigation rail, scan button; LS-01, LS-02), wiring of feature routes, logging of crashes and opened screens to the error log | in place |
| `:core:model` | `hivedirector.jvm.library` | Pure Kotlin/JVM | Domain entities and value types, validation, calculations, QR content format, label layout, merge, sync file codec, error log rules and report text, repository and service interfaces, the colony selection of this device (`ColonySelection`; WA-08), the interface that makes records from a template for many colonies in one transaction (`TemplateApplier`; TP-20) | in place |
| `:core:data` | `hivedirector.android.library`, `.hilt` | Android library | Room database, DAOs, repository implementations, sync file access via SAF, sync runner, DataStore settings, the error log file and the trail of record changes, the phone's position from Android's location service (`PositionProvider`, AL-01) | in place |
| `:core:ui` | `hivedirector.android.library`, `.android.compose` | Android library | Theme (honey colours, Android's dynamic colours when chosen, light or dark; LF-01, LF-09), common components (top bar, queen badge, note chip, fact item, search field, apiary filter, searchable picker, confirm and notice dialogs, save and delete buttons of a form, `ReadableScaffold` with the width limit of LS-03 and LS-04), the QR matrix of the labels (ZXing), sharing a file from the cache through the one `CacheFileProvider` (`CacheFileSharing`: labels, error report, manual, register, hours, logbook, operation book, bookings, sales and evaluation tables; [ADR 0107](../07-decisions/0107-one-file-provider-for-the-cache.md)) and a stored attachment through the one `AttachmentFileProvider` (`AttachmentSharing`: photos, receipts, lab reports, with the message when no app opens the file), pages of text and tables written as PDF (`TextPagePdf`, `PdfLine`: register, logbook, operation book), `LocalErrorLog` for what a screen catches itself (set by `MainActivity`), the attachment block of a form (`AttachmentBlock` and `AttachmentBlockController`: pictures and PDFs, the limit, the removal after a question, the hint without sync; used for the Körung reports KO-05 and the receipts of purchases and bookings TR-02, MO-05), string resources shared by several features | in place |
| `:core:testing` | `hivedirector.jvm.library` | Pure Kotlin/JVM, test code only | Fakes of the repository interfaces, test data and the main dispatcher extension shared by the tests of several modules; used as `testImplementation` only | in place |
| `:feature:hives` | feature | Feature | Apiaries with their position (from the phone, pasted or shared from a map app) and navigation, the contacts of the apiaries with call and the system's contact picker, hives with their history of apiaries, colonies, placements, selecting colonies, migrating hives | in place |
| `:feature:queens` | feature | Feature | Queens with their pedigree, their assignments to colonies, the queen section of the colony detail as a slot for `:feature:hives` (QN-01 to QN-17, M28); the Varroa tests and the exclusion from breeding, the traits of the colonies, the yield, the yearly assessment with its winter hardiness, the Körung results with their Körung reports and the daughters of a queen (BT-01 to BT-12, KO-01 to KO-07, QN-09); the breeding functions follow the gate of the business area (QN-17) | in place |
| `:feature:inspections` | feature | Feature | Inspection edit with its photos (PH-01 to PH-06) and the inspection section of the colony detail (next due date, history) | in place |
| `:feature:reminders` | feature | Feature | Treatments, tasks, treatments and tasks for many colonies, the open tasks of an apiary or a container for other features, due overview with the open out-winterings of the breeding assessments (RM-40), notification scheduling, boot receiver, notification permissions | in place |
| `:feature:calendar` | feature | Feature | The calendar (month and agenda) and the form of an event (CA-01 to CA-18); reads the due items from `DueItemsSource` in `:core:model`, so it shows what the due overview shows | in place |
| `:feature:harvest` | feature | Feature | Honey removals, extractions, batches, entries, containers with a screen each and container types, and the harvest section of the colony detail; the honey quality: analyses with lab reports, fillings, re-liquefyings, the cleaning log and the operation book as PDF ([honey quality](../02-features/honey-quality.md)); the limits are `HoneyLimits` in `:core:model` ([ADR 0074](../07-decisions/0074-honey-quality-data-in-the-free-harvest.md)) | in place |
| `:feature:labels` | feature | Feature | Label page export (PDF) for selected hives and containers and in advance, in the colour of the hive type | in place |
| `:feature:register` | feature | Feature | Treatment register: medicine purchases with receipts, the year view and its PDF; the photos of the inspection edit are in `:feature:inspections`, the pictures and the full-screen view of attachments in `:core:ui`, the camera in the app in `:feature:scanner`; the PDF of the register (`PdfDocument`) is made in this module with the text pages of `:core:ui` ([attachments and register](../02-features/attachments-and-register.md)) | in place |
| `:feature:formation` | feature | Feature | Colony formation (CF-01 to CF-17): the form, the list of formed colonies and the formation page; the transaction that makes colony, hive, placement, queen assignment, formation record and tasks lives in a repository of `:core:data`; the start page of the area "Breeding" is in `:app`, which wires the modules of `:feature:queens` and this one | in place |
| `:feature:rearing` | feature | Feature | Queen rearing (RS-01 to RS-09, RS-20, M43): the list of rearing series, the page and the form, and the link of a task to its series as a slot for `:feature:reminders`; the transaction that makes a series with its tasks lives in a repository of `:core:data` | in place |
| `:feature:scanner` | feature | Feature | CameraX + ML Kit scanner and the CameraX camera for photos (PH-01, TR-02) with the torch in every camera view, the consent for Google's scanning library and the camera permission before any camera view (QR-55), scan result handling, selecting colonies by scan, opening a label's link, creating a hive from a label printed in advance, scanning hive after hive for removals, picking and creating containers from their labels, scanning hive after hive with a template (TP-21) | in place |
| `:feature:templates` | feature | Feature | Templates for treatments, tasks and inspections: list, order, edit (TP-01 to TP-04), the quick actions of the colony detail with undo (TP-10, TP-11), a template for the selected colonies with the summary (TP-20 to TP-23); the inspection values of a template come from a slot filled by `:feature:inspections` | in place |
| `:feature:time` | feature | Feature, business | Time tracking: entries, the timer, totals and CSV export (TT-01 to TT-08); the business start page is in `:app` | in place |
| `:feature:logbook` | feature | Feature, business | Vehicle logbook: vehicles, trips, totals, CSV and PDF export (VL-01 to VL-09) | in place |
| `:feature:money` | feature | Feature, business | Income and expenses: bookings, subcategories, receipts, the ZIP export with CSV, PDF and receipts (MO-01 to MO-12) | in place |
| `:feature:stock` | feature | Feature, business | Material and stock: items, bookings, the item choice of the filling as a slot for `:feature:harvest` (ST-01 to ST-13) | in place |
| `:feature:sales` | feature | Feature, business | Products, customers, sales, the honey stock with corrections, traceability (SA-01 to SA-15) | in place |
| `:feature:evaluations` | feature | Feature, business | The key figures of a year with tables and charts drawn in Compose (EV-01 to EV-12) | in place |
| `:feature:map` | feature | Feature | The maps: placing an apiary by a tap, the map of all apiaries (AM-01 to AM-12) and the map of the weather stations, which reads the list and the held days through `:core:model` and fetches no weather data (AM-13 to AM-17); MapLibre only for the map view; depends on `:core:model`, `:core:data` and `:core:ui` only, no other feature ([ADR 0104](../07-decisions/0104-map-with-openstreetmap-tiles-used-lightly.md)) | in place |
| `:feature:weather` | feature | Feature | The growing degree sum of the chosen weather stations: the screen with its cards and course, the choice of stations (its map is in `:feature:map`, wired by `:app`), fetching in steps with progress (GD-06 to GD-18); depends on `:core:model`, `:core:data` and `:core:ui` only, no other feature depends on it (GD-21) | in place |
| `:feature:sync` | feature | Feature | Sync screen, folder selection with a lasting permission, the connected person folders (BU-04 to BU-08), notices, the dot on "More" | in place |
| `:feature:settings` | feature | Feature | Season intervals, reminder time, permission status (filled in by `:feature:reminders`); label page layout and what the labels show; the switch for the scanner data consent (QR-56); people of the operation; all hive types with their colour, removals and comb weight | in place |
| `:feature:about` | feature | Feature | About screen: version, license, third-party libraries, privacy note, legal notice, error report (show, share, delete); opens the user manual (UM-01) | in place |

`feature` in the table is the convention plugin `hivedirector.android.feature` (library, Compose, Hilt and the common libraries; [ADR 0106](../07-decisions/0106-convention-plugin-for-feature-modules.md)).

Namespace root: `de.oswaldpitscheider.hivedirector`. Module packages follow the module path: `…hivedirector.core.model`, `…hivedirector.feature.hives`, and so on.

A feature module is created in the milestone that builds its first screen, not earlier.

### Dependency Rules
```mermaid
flowchart LR
    app[":app"] --> features[":feature:*"]
    app --> model[":core:model"]
    features --> ui[":core:ui"]
    features --> data[":core:data"]
    data -- api --> model
    ui --> model
```
- `:core:model` depends on no other module and on no Android or AndroidX library. Allowed: Kotlin standard library, `kotlinx-coroutines-core`, `kotlinx-serialization-json`.
- `:core:testing` depends on `:core:model` (and its test fixtures) only, plus the test libraries. Other modules use it only as `testImplementation`.
- `:core:data` depends on `:core:model` and exposes it as `api`.
- `:core:ui` depends on `:core:model` only (for display of domain types), never on `:core:data`.
- Feature modules depend on `:core:ui` and `:core:data` (for Hilt bindings) and use repositories only through the interfaces from `:core:model`.
- **Shared building blocks live in `:core:ui`.** What more than one feature needs, such as sharing a file, showing an attachment or drawing pages of text as PDF, is written once there; a feature that needs the same thing as another extends it instead of copying it.
- Features import from `:core:data` only the Hilt wiring in its package `…core.data.di` (for example the `@ComputationDispatcher` qualifier); everything else they reach through the interfaces of `:core:model` ([ADR 0073](../07-decisions/0073-dependency-rules-are-checked-in-the-build.md)). `:app` wires `:core:data` into the application and may use it for that.
- **Feature modules never depend on each other.** Navigation between features goes through route definitions that `:app` wires together. Where a screen shows a part owned by another feature, it takes a composable slot that `:app` fills, e.g. the colony detail of `:feature:hives` shows the inspection section of `:feature:inspections`, the withdrawal notice (at the top), treatments and tasks of `:feature:reminders`, the harvest of `:feature:harvest` and the queen of `:feature:queens`; the colony list of an apiary, a container and a batch show the open tasks of `:feature:reminders`. A list that mixes records of several features, such as the colony history, takes a row slot per kind and sorts the records itself ([ADR 0046](../07-decisions/0046-colony-history-with-rows-from-the-features.md)). A feature exposes its entry routes as a small public API (route objects implementing `NavKey` plus an entry builder such as `fun EntryProviderScope<NavKey>.hivesEntries(...)`). `:app` owns the back stack ([ADR 0018](../07-decisions/0018-navigation-3.md)).
- `:app` depends on all feature modules and contains no screens of a feature. It holds the scaffold and the start pages of the areas that gather other modules' entries (More, Business start page); each of them only lists entries and opens routes.
- Business modules live in their own feature modules under the "Business" area, shown in the extended view ([ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)). Beekeeping modules never depend on them, so the view can show or hide the area as a whole.
- The rules of this section are checked by `python3 tools/module-check.py` and its tests ([ADR 0073](../07-decisions/0073-dependency-rules-are-checked-in-the-build.md)).

## Layers
| Layer | Lives in | Contains | Rules |
|---|---|---|---|
| Domain | `:core:model` | Entities (immutable `data class`es), value types (`HiveNumber`, `Grams`, `Scale1to5`), enums with stable codes, validation, calculations, `QrCode`, `LabelLayout`, `SyncMerge`, `SyncFileCodec`, repository interfaces, use cases | No I/O, no Android, no `System.currentTimeMillis()`: time comes from an injected `Clock`, IDs from an injected `IdGenerator` |
| Data | `:core:data` | Room entities and DAOs, mappers to domain types, repository implementations, SAF file access, `SyncRunner`, DataStore settings | Every write that touches more than one record runs in one transaction. Every change increases `version` and sets `updatedAt`/`updatedBy`. |
| Presentation | `:feature:*`, `:core:ui` | Compose screens, ViewModels exposing `StateFlow<ScreenState<…>>` or a screen-specific `UiState`, navigation graphs | No business rules in composables or ViewModels beyond mapping and input handling |
| Platform | the feature that needs it | Notification scheduling (`AlarmManager`) and boot receiver in `:feature:reminders`; CameraX + ML Kit in `:feature:scanner`; the MapLibre map view in `:feature:map`, its start-up, tile requests and cache in `:core:data`; PDF rendering (`android.graphics.pdf.PdfDocument`) in `:feature:labels`, `:feature:register` and `:feature:logbook`; SAF folder picker in `:feature:sync` | Wrapped behind interfaces defined in `:core:model` where business logic calls them |

## Key Components
| Component | Module | Responsibility |
|---|---|---|
| `Clock`, `IdGenerator`, `DeviceIdProvider`, `TimeZoneProvider` | model (interface), data (impl) | Make time, UUIDs, device ID and the current time zone injectable and testable |
| `RecordMeta` | model | Common fields `id`, `version`, `updatedAt`, `updatedBy`, `deletedAt` and the rules to touch and delete a record |
| `QrCode` | model | Encodes and parses the label links of hives and containers (`https://hivedirector.app/h/<UUID>?n=…`, with `&k=c` for a container) |
| `QrMatrix` | core:ui | Turns QR content into the matrix of modules the labels draw, with ZXing core |
| `ScreenState`, `StateContent` | core:ui | Loading, content and empty state of a screen, and the composable that shows each of them |
| `LabelLayout` | model | Calculates label rectangles on A4 pages from the label page settings |
| `DueDateCalculator` | model | Next inspection due, end of withdrawal period, season default for today |
| `SeasonIntervals` | model | Season default intervals as periods by start day ([ADR 0016](../07-decisions/0016-season-periods-by-start-date.md)) |
| `Placements`, `QueenColour`, `HarvestTotals`, `HoneyRemovals`, `HarvestContainers` | model | Current hive and colony, hive on a date, queen marking colour, batch total, whether honey can be removed and its estimate, what the containers hold |
| `LabelSizes`, `LabelGroups`, `HiveTypePrefixes` | model | The label size and the prefix of a type, and the pages per size when labels of several sizes are printed together (HT-13, HT-14, QR-52) |
| `ViewMode` | model (interface), data (`SettingsViewMode`) | Whether this device shows the extended view with the business area and the breeding functions (BU-02, BU-17, [ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)) |
| `SyncArea`, `PersonalRecords` | model (rules), data (`RoomPersonalRecords`) | The beekeeping file and one file per person; which records belong to which person and the folder a person is synced to (BU-04 to BU-08, [ADR 0070](../07-decisions/0070-person-folders-and-vehicles-in-the-beekeeping-file.md)) |
| `TimeEntryInput`, `TimerRules`, `TimeTotals`, `TimeCsv` | model | Validation of hours, the minutes of a timer, totals of a period, the CSV of the hours (TT-01 to TT-07) |
| `TripInput`, `TripTotals`, `TripSuggestions`, `TripCsv`, `ReportPages` | model | Validation of trips, totals per vehicle and person, the start reading and the last purposes, the CSV and the pages of the logbook (VL-02 to VL-08) |
| `SyncMerge` | model | Pure `merge(local, remote, base) -> MergeResult(records, notices)`; `base` holds the per-record `syncedVersion` |
| `SyncFileCodec` | model | JSON ↔ sync snapshot with kotlinx-serialization, deterministic output, format version upgrades |
| `SyncRunner` | data | Runs the sync steps from the [sync format](sync-format.md#a-sync-run), one at a time |
| `SettingsRepository` | model (interface), data (impl, DataStore) | Device-local settings from the [data model](../03-domain/data-model.md#device-local-data-not-synced) |
| `ReminderScheduler` | model (interface), feature:reminders (impl) | Reschedules all notifications from current data: one exact alarm on the next day with something due ([ADR 0022](../07-decisions/0022-one-daily-alarm.md)). Called on every data change, by the alarm itself and after restart, time change and app update |
| `ScanResolver`, `ContainerScans` | model | What a scanned text leads to: colony, hive, new hive or notice (QR-22–QR-25); the colony for the modes that scan hive after hive (HV-14, TP-21); the batch or offer of a container (QR-45, QR-47) |
| `DueItems`, `NotificationPlan` | model | Everything due (RM-37) and when the daily alarm rings (RM-31, RM-38, RM-39) |
| Repositories | model (interface), data (impl) | One per aggregate: apiaries, hives with their stays, colonies with placements, inspections, treatments, harvest batches with entries, honey removals, extractions, containers, container types, tasks, people, own hive types, hive type settings, templates, medicine purchases and attachments, time entries, vehicles and trips, honey analyses, fillings, re-liquefyings and cleanings, contacts of the apiaries, queens with their assignments, needle and powdered sugar tests, breeding assessments, Körung results (M28), rearing series with their mating nucs and tasks, mating stations (M43); from M27 stock items with bookings, bookings with subcategories, products, customers, sales with lines and honey corrections |
| `ErrorLog` | model (interface, rules, report text), data (impl, file) | Keeps errors, crashes and the trail of the last actions on the device; every place that catches an error reports it ([ADR 0030](../07-decisions/0030-local-error-log-shared-by-the-user.md)) |

## Cross-Cutting Rules
- **Threading:** Repositories expose `Flow` for reads and `suspend` functions for writes. Dispatchers are injected, so tests use `StandardTestDispatcher`. Lists and due items are calculated on the dispatcher qualified `@ComputationDispatcher`, never on the main thread, and look up the records of a colony once (`RecordsByColony`); the colony list, the apiary overview and the due items read only the latest inspection per colony (`InspectionRepository.observeLatestPerColony`); a scale test with the reference data of a large operation keeps them under 300 ms (LO-01).
- **Dependency injection:** Hilt. Modules add the `hivedirector.hilt` plugin together with their first injected class.
- **Errors:** Expected failures (validation, missing permission, damaged sync file) are returned as typed results (`sealed interface`), not thrown. Exceptions are for programming errors.
- **Strings:** All user-facing text lives in string resources (`values/` English, `values-de/` German) of the module that shows it. Domain code returns codes or typed results, never display text.
- **Dates:** `java.time` (`LocalDate`, `Instant`), see [value conventions](../03-domain/data-model.md#value-conventions).
- **Logging:** No personal data or file contents in logs. Every place that catches an exception reports it to `ErrorLog` with its area; the log replaces addresses by placeholders ([error report](../02-features/error-report.md)). Nothing goes to Android's system log.
- **Database:** Room with exported schemas checked into the repo. Every schema change gets a migration and a migration test (see [testing strategy](../06-quality/testing-strategy.md)). No SQL foreign keys; every reference column has an index, and repositories enforce the reference rules ([ADR 0017](../07-decisions/0017-no-sql-foreign-keys.md)). Columns: UUIDs as text, `LocalDate` as ISO text (`2026-06-15`), `Instant` as epoch milliseconds, enums by their stable code, weights in grams. Each table has the common fields plus a nullable `syncedVersion`.
