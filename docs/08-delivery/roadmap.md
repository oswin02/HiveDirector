# HiveDirector – Roadmap

As of: 2026-11-07. Status: draft.

The order in which the app is built, from an empty repository to the MVP. Each milestone ends with `./gradlew test` passing, with a passing test for every acceptance criterion assigned to it, and with the milestone check from `CLAUDE.md` before its release. Later milestones build on earlier ones; do not skip ahead.

| # | Milestone | Contents | Criteria | State |
|---|---|---|---|---|
| M0 | Project skeleton | Gradle multi-module build, convention plugins, version catalog, Hilt app, empty Compose activity with a Robolectric smoke test, strings in English and German, release signing from home properties | [tech stack](../04-architecture/tech-stack-and-build.md) | done |
| M1 | Domain core | `RecordMeta`, `Clock`, `IdGenerator`; all entities and enums from the [data model](../03-domain/data-model.md); validation; calculated values (queen colour, due dates, withdrawal end, batch total); `QrCode` | HM-02, HM-04, HM-11, HM-17, HM-22, HM-23, HM-26, HM-36, IN-02–05, IN-07, HV-04, HV-06, RM-01–05, RM-11, RM-12, RM-14, RM-15, QR-01–04 | done |
| M2 | Persistence | Room database with schema export, DAOs, repository implementations, transactions for placements, deletion with cascades and tombstones, device-local settings, device ID | HM-03, HM-12, HM-16, HM-18, HM-24, HM-25, HM-27, HM-30–32, HM-37, HV-08, HV-09 | done |
| M3 | App shell and hive management | `:core:ui` (theme, common components), navigation, bottom bar in `:app`; `:feature:hives` with apiaries, hives, colonies, placements (lists, detail, edit, move) | HM-* except HM-13 and HM-35, UI flow "create a colony" | done |
| M4 | Inspections | Inspection edit and history | IN-* except IN-08 and IN-09, UI flow "record an inspection" (without scan) | done |
| M5 | Treatments and reminders | Treatments, custom reminders, due overview, notification scheduling, permissions, reboot handling, settings for intervals and time | RM-*, UI flow "set a reminder" | done |
| M6 | Honey harvest | Batches and entries | HV-* | done |
| M7 | QR labels and scanner | Label layout, PDF export, settings for the label page, CameraX + ML Kit scanner, scan-to-inspect | QR-*, IN-08, IN-09, UI flow "print labels", UI flow "record an inspection" via scan | done |
| M8 | Sync | Sync file codec, merge, sync runner, folder selection, triggers, notices, sync screen | SY-01–SY-20, HM-13, HM-35, all tests in [sync format](../04-architecture/sync-format.md#tests) | done |
| M9 | Release readiness | App icon, about screen with license, Android backup without the device state, review of all German and English strings, signed release build and App Bundle, store listing and privacy policy | AB-*, SY-21 | done |
| M10 | Look and feel | Honey colours by default with a switch for wallpaper colours, queen badge, colony cards with latest inspection, strength and notes, due overview grouped by urgency, colony detail header ([look and feel](../02-features/look-and-feel.md)) | LF-* | done |
| M11 | Error report | Error log on the phone with a trail of the last actions, report under "About" shared by the beekeeper ([error report](../02-features/error-report.md)) | ER-* | done |
| M12 | Large operations | Fast lists and sync with 1000 colonies, sync format 2 (gzip), navigation by apiary with apiary overview, search and filters, natural sorting, colonies without names, due items and one daily notification by apiary, searchable pickers, labels per apiary ([large operations](../02-features/large-operations.md)) | LO-* | done |
| M13 | Working at the apiary | People, tasks instead of reminders, rounds through an apiary, actions for many colonies, migration of whole apiaries or selected hives with a history of apiaries ([working at the apiary](../02-features/working-at-the-apiary.md)); QR codes as links that open the app ([ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)) | WA-*, QR-01, QR-03, QR-26 | done |
| M14 | Large screens | Navigation rail from medium width, content width limited on tablets and Chromebooks, tablet screenshots for the store ([large screens](../02-features/large-screens.md)) | LS-* | done |
| M15 | Smoother setup | The first scan of a new label records the hive with its colony, "Put in colony" on an empty hive, scan button in the hive picker ([ADR 0040](../07-decisions/0040-scan-sets-up-hive-and-colony.md)); colony and hive detail limited to the recent entries with a colony history, recently done tasks and tasks for several colonies in one row in the Due tab ([ADR 0041](../07-decisions/0041-recent-entries-first.md)) | QR-25, QR-27, HM-39–43, WA-16, WA-17 | done |
| M16 | Hive types and nicer labels | Predefined and own hive types with filter; labels in a new design with the app icon and `hivedirector.app` and the colour of the hive type ([ADR 0047](../07-decisions/0047-label-colour-by-hive-type.md)), website for visitors without the app, a label preview that stays responsive with many labels ([hive types and labels](../02-features/hive-types-and-labels.md), [ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md)); from EXT-09 and EXT-17 | HT-*, QR-28–QR-41 | done |
| M17 | Templates and quick actions | Templates for treatments, tasks and inspections; quick actions on the colony detail; a template for the selected colonies or by scanning hive after hive, with undo ([templates and quick actions](../02-features/templates-and-quick-actions.md), [ADR 0043](../07-decisions/0043-withdrawal-days-in-templates.md)); from EXT-08 | TP-* | done |
| M18 | Apiary position and navigation | Position of an apiary from the phone, coordinates pasted or shared from a map app, navigation with the beekeeper's map app; no map in the app ([apiary position and navigation](../02-features/apiary-location.md), [ADR 0051](../07-decisions/0051-no-map-position-from-gps-and-other-apps.md)); from EXT-10 | AL-* | done |
| M19 | Honey removal | Honey removal per colony in full honey combs or kg, with an estimate from the weight of a full comb per hive type; the batch is given after the extraction with extractions of their own and containers; all hive types editable in the settings, with removal switched off for nucleus boxes and mating nuc ([honey harvest](../02-features/harvest.md), [ADR 0055](../07-decisions/0055-honey-removal-at-the-colony-batch-after-the-extraction.md), [ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md)) | HV-12 to HV-27, HT-11, HT-12 | done |
| M20 | Label sizes per type | Label size and prefix for labels in advance per hive type, container types with their own size and prefix, labels of several sizes on pages per size ([ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)) | HT-13, HT-14, HV-28, HV-29, QR-52, QR-53 | done |
| M21 | Move hives by scan | At the target apiary, scan the hives of other apiaries and migrate them in one go ([working at the apiary](../02-features/working-at-the-apiary.md), [ADR 0063](../07-decisions/0063-scan-hives-to-the-target-apiary.md)) | WA-20 | open |

Green milestones are done. When a milestone's state changes in the table, change the `class` line too.

```mermaid
flowchart LR
    M0["M0 Project skeleton"] --> M1["M1 Domain core"] --> M2["M2 Persistence"] --> M3["M3 App shell and<br/>hive management"]
    M3 --> M4["M4 Inspections"] --> M5["M5 Treatments and<br/>reminders"] --> M6["M6 Honey harvest"] --> M7["M7 QR labels and<br/>scanner"] --> M8["M8 Sync"] --> M9["M9 Release readiness"] --> M10["M10 Look and feel"] --> M11["M11 Error report"] --> M12["M12 Large operations"] --> M13["M13 Working at<br/>the apiary"] --> M14["M14 Large screens"] --> M15["M15 Smoother setup"] --> M16["M16 Hive types and<br/>nicer labels"] --> M17["M17 Templates and<br/>quick actions"] --> M18["M18 Apiary position<br/>and navigation"] --> M19["M19 Honey removal"] --> M20["M20 Label sizes<br/>per type"] --> M21["M21 Move hives<br/>by scan"]
    classDef done fill:#c8e6c9,stroke:#2e7d32,color:#000
    class M0,M1,M2,M3,M4,M5,M6,M7,M8,M9,M10,M11,M12,M13,M14,M15,M16,M17,M18,M19,M20 done
```

## After the MVP
Planned extensions are collected in the [backlog](backlog.md). Each gets its own milestone here once its specification is written. After M18 the business area follows (EXT-01, EXT-02, EXT-11 to EXT-14, premium, [ADR 0036](../07-decisions/0036-business-area-is-premium.md)); its open questions come first.
