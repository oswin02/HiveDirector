# HiveDirector – Vision

As of: 2026-11-20. Status: draft (derived from the requirements and the README).

## Purpose
HiveDirector is a universal beekeeping app for Android. Beekeepers use it at the apiary to keep track of their hives, colonies, inspections, treatments and honey harvests, and to be reminded when the next inspection or the end of a withdrawal period is due.

## Target Users
- Hobby and part-time beekeepers with a few to a few dozen colonies
- Professional operations with up to about a hundred apiaries and a thousand colonies, which plan and work by apiary and migrate their hives
- Beekeeping operations in which several people work with several devices on the same data, and whose management also keeps the books: trips, working hours, stock, sales, income and expenses
- Users who work outdoors at the hive, often with gloves, poor reception and little time per colony
- Users who want to keep their data under their own control

## Guiding Principles
These principles decide trade-offs that the detailed documents do not cover.

1. **Offline first.** Every feature works without a network connection. Sync is optional and never blocks the user.
2. **Your data stays yours.** No HiveDirector account, no HiveDirector server, no advertising, no data sent to the developer. The only data leaving the device on the app's own initiative is the usage and performance data of Google's scanning library, without images (AB-05). Data lives on the device and, if the user wants, in a file in their own cloud storage.
3. **Fast at the hive.** Recording an inspection must be possible in a few taps. Almost every field is optional, so a quick note with just a date can be saved.
4. **The physical hive is the anchor.** Each hive carries a QR code for life. Scanning it is the quickest way to the right colony.
5. **No guessing on behalf of the user.** The app never invents medical or legal values (e.g. withdrawal periods) and never resolves data conflicts silently. When a sync overwrites or cancels a change, it shows a notice; when data becomes inconsistent, it lets the user decide.
6. **Readable data.** The sync files are JSON, compressed with gzip; unpacked, users and developers can read them and are not locked in. *Changed 2026-11-02:* previously uncompressed ([ADR 0032](../07-decisions/0032-sync-format-2.md)).
7. **Open source and open data.** The app is open source under the Apache License 2.0 ([ADR 0082](../07-decisions/0082-open-source-under-apache-2.md)), and its data format is open and documented, so beekeepers can always take their data with them.

## MVP Scope
The first release covers exactly the five features listed in the [requirements](requirements.md#feature-scope-mvp), plus sync:

| Feature | Specification |
|---|---|
| Hive management | [hive-management.md](../02-features/hive-management.md) |
| Inspections | [inspections.md](../02-features/inspections.md) |
| Honey harvest | [harvest.md](../02-features/harvest.md) |
| Reminders and treatments | [reminders.md](../02-features/reminders.md) |
| QR codes and labels | [qr-codes-and-labels.md](../02-features/qr-codes-and-labels.md) |
| Sync | [sync.md](../02-features/sync.md) |

## Out of Scope for the MVP
Planned extensions after the MVP are collected in the [backlog](../08-delivery/backlog.md).

- Photos per inspection
- Direct WebDAV/Nextcloud, Dropbox or OneDrive SDK integration (see [requirements](requirements.md#later))
- Merging cloud conflict copies of the sync file
- Statistics and charts
- Sharing data between different beekeeping operations or associations. Sharing within one operation, by several people using the same sync folder, is part of the MVP.
- iOS, web or desktop versions
- Languages other than German and English
