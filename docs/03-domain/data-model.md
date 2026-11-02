# HiveDirector – Data Model

As of: 2026-11-02. Status: binding.

This document describes the domain model behind the MVP features in the [requirements](../01-product/requirements.md). If the two disagree, the requirements apply. The JSON representation used for sync is described in the [sync format](../04-architecture/sync-format.md).

The model lives as plain Kotlin types in `core/model` and is mirrored by Room entities in `core/data`.

## Terms
English names are used in code, German names in the German UI. The full list with meanings is in the [glossary](../01-product/glossary.md).

## Common Fields
Every synced record has these fields. They implement the merge rules from the requirements.

| Field | Type | Rule |
|---|---|---|
| `id` | UUID | Created once, never changes |
| `version` | Int ≥ 1 | 1 on creation, +1 on every change, including deletion |
| `updatedAt` | Instant (UTC) | Time of the last change |
| `updatedBy` | UUID | Device ID of the device that made the last change |
| `deletedAt` | Instant (UTC), nullable | Set when the record is deleted (tombstone) |

`updatedAt` and `deletedAt` are truncated to milliseconds when they are set, matching the precision of the [sync format](../04-architecture/sync-format.md). This keeps a record unchanged after a round trip through the sync file.

A record with `deletedAt` set is a tombstone. Tombstones are hidden in the UI and removed permanently 180 days after `deletedAt`.

## Value Conventions
- **Dates** without a time of day (inspection date, harvest date) are `LocalDate`.
- **Points in time** (`updatedAt`, `deletedAt`) are UTC `Instant`.
- **Today** is the local date of the device, in its current time zone. Rules such as "not in the future" compare against it.
- **Weights** are whole grams (`Int`). The UI shows kg.
- **Scales** (colony strength, food stores) are integers from 1 (very weak or very low) to 5 (very strong or plenty). A missing value means "not assessed".
- **Enums** are stored by a stable code (`ACTIVE`, `SWARM`, …). Codes are never renamed. New codes may be added.
- **Text** fields are trimmed. An empty string is stored as `null`.
- **Field names** in this document are the names in the sync file. A Kotlin property whose type already carries the unit may leave out the unit suffix, e.g. `amount: Grams` for `amountGrams`. The sync file codec maps it to the name given here.
- Most fields other than the identifying ones are optional, so a quick inspection at the hive can be saved with just a date.

## Entities

### Overview
Solid lines are hard references, dashed lines soft references (see [references](#references)). Common fields and calculated values are left out.

```mermaid
erDiagram
    Apiary |o..o{ Hive : "apiaryId"
    Hive ||..o{ ColonyPlacement : "hiveId"
    Colony ||--o{ ColonyPlacement : "colonyId"
    Colony ||--o{ Inspection : "colonyId"
    Hive |o..o{ Inspection : "hiveId"
    Colony ||--o{ Treatment : "colonyId"
    Colony |o--o{ Reminder : "colonyId"
    HarvestBatch ||--o{ HarvestEntry : "batchId"
    Colony |o..o{ HarvestEntry : "colonyId"
```

### Apiary
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | |
| `locationText` | String | no | Address or description |
| `latitude`, `longitude` | Double | no | Both set or both empty. Latitude −90 to 90, longitude −180 to 180. |
| `notes` | String | no | |

### Hive
| Field | Type | Required | Notes |
|---|---|---|---|
| `number` | String | yes | Human-readable, e.g. `V-2026-014`. 1–32 characters after trimming. Must not contain `\|`. |
| `name` | String | no | Shown on the label next to the QR code. Falls back to `number`. |
| `apiaryId` | UUID | no | |
| `status` | HiveStatus | yes | `ACTIVE`, `RETIRED` |
| `notes` | String | no | |

- The QR code is not stored. It is generated from `number` and `id` in the format `HD|<number>|<id>` (see requirements).
- `number` is unique among live hives on the device, ignoring case; saving a duplicate is rejected. Duplicates can still arise from sync. They are shown as a warning and never block scanning, because scanning uses the UUID.
- A hive with an open placement cannot be set to `RETIRED` or deleted. A hive with only closed placements can be deleted; its history stays (see [deleting](#deleting)).
- Whether a hive is occupied or empty is not stored; it follows from its placements.
- No colony can be placed in a `RETIRED` hive.

### Colony
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | no | Optional since M12; without it the colony is shown by its hive's number (LO-08, [ADR 0034](../07-decisions/0034-colony-known-by-its-hive.md)) |
| `origin` | ColonyOrigin | no | `SWARM`, `SPLIT`, `PURCHASED`, `PACKAGE`, `OTHER` |
| `originNotes` | String | no | E.g. the mother colony or the seller |
| `queenYear` | Int | no | Year the queen hatched. 2000 to the current year. |
| `queenMarked` | Boolean | no | |
| `queenNotes` | String | no | Breed, line, clipped wing |
| `status` | ColonyStatus | yes | `ACTIVE`, `DEAD`, `MERGED`, `SOLD`, `ABSCONDED` |
| `inspectionIntervalDays` | Int | no | Overrides the season default. Range 1–60. |
| `notes` | String | no | |

- The queen marking colour follows from `queenYear` with the international colour code. It is calculated, not stored.
- Only `ACTIVE` colonies get inspection reminders.
- The status can change between any two values, including back to `ACTIVE`. Returning to `ACTIVE` does not reopen a placement.

### ColonyPlacement
Records that a colony lives in a hive, and keeps the history when it moves.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | |
| `hiveId` | UUID | yes | |
| `from` | LocalDate | yes | Not in the future |
| `to` | LocalDate | no | Empty while the colony is still in this hive. Not before `from`. |

- A colony has at most one open placement (without `to`). A hive has at most one open placement.
- Placements of the same hive, or of the same colony, do not overlap; they share at most the move day ([ADR 0021](../07-decisions/0021-no-overlapping-placements.md)).
- Moving a colony closes the old placement and opens a new one on the same day, in one transaction.
- Only `ACTIVE` colonies can be placed in a hive.
- When a colony leaves the `ACTIVE` status, its open placement is closed with today's date.
- If sync produces two open placements for the same colony or hive, the app shows a notice and asks the user to resolve it. It does not guess.

### Inspection
| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | |
| `hiveId` | UUID | no | The hive of the colony's placement on the inspection `date`, determined when saving and again when the date changes. On a move day the new placement applies. Empty if the colony had no placement on that date. |
| `date` | LocalDate | yes | Not in the future |
| `strength` | Int 1–5 | no | Colony strength |
| `broodFrames` | Int 0–30 | no | Number of frames with brood |
| `eggsSeen` | Boolean | no | |
| `openBroodSeen` | Boolean | no | |
| `cappedBroodSeen` | Boolean | no | |
| `queenSeen` | Boolean | no | |
| `queenCells` | QueenCells | no | `NONE`, `PLAY_CUPS`, `SWARM`, `SUPERSEDURE`, `EMERGENCY` |
| `queenlessSuspected` | Boolean | no | |
| `foodStores` | Int 1–5 | no | |
| `notes` | String | no | |

### Treatment
| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | |
| `date` | LocalDate | yes | Start of the treatment. Not in the future. |
| `endDate` | LocalDate | no | Last day of the treatment, for treatments over several days. Not before `date`; may be in the future. |
| `product` | String | yes | As written on the package |
| `dose` | String | no | Free text, e.g. "50 ml" |
| `withdrawalDays` | Int ≥ 0 | yes | Taken from the product label by the user. The app never suggests a value. |
| `notes` | String | no | |

### HarvestBatch
| Field | Type | Required | Notes |
|---|---|---|---|
| `code` | String | yes | Batch code printed on the jars, e.g. `2026-07-A`. Unique among live batches on the device, ignoring case; saving a duplicate is rejected. |
| `date` | LocalDate | yes | Extraction date |
| `extractorName` | String | no | |
| `honeyType` | String | no | E.g. spring honey, forest honey |
| `notes` | String | no | |

### HarvestEntry
| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | |
| `colonyId` | UUID | no | Empty when the amount is recorded for the whole extractor |
| `amountGrams` | Int > 0 | yes | |

- The batch total is the sum of its entries. It is calculated, not stored.
- A batch can mix entries with and without a colony.

### Reminder
User-created reminders only. Inspection due dates and ends of withdrawal periods are calculated, never stored (see below).

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | no | Empty for general reminders |
| `dueDate` | LocalDate | yes | |
| `title` | String | yes | |
| `notes` | String | no | |
| `doneAt` | Instant | no | Set when the user marks it as done |

## Calculated Values
These values are never stored, so they cannot conflict during sync. Each calculation gets JVM unit tests.

| Value | Rule |
|---|---|
| Current hive of a colony | The hive of its open placement |
| Current colony of a hive / hive empty | The colony of its open placement; empty if there is none |
| Hive of a colony on a date | The hive of the placement with `from` ≤ date ≤ `to` (or `to` empty). On a move day the placement with the later `from` applies. Empty if there is none. |
| Season default for a date | The interval of the season period whose start day is the latest on or before the date, counted back over the year end |
| Next inspection due | Date of the latest inspection + `inspectionIntervalDays` of the colony, or the season default for today's date if empty. Without any inspection: the date of the colony's first placement + interval. |
| End of withdrawal period | (`endDate`, or `date` if empty) + `withdrawalDays`. The app reminds the user on this date. |
| Batch total | Sum of `amountGrams` of the batch's entries |
| Queen marking colour | From `queenYear`: years ending in 1/6 white, 2/7 yellow, 3/8 red, 4/9 green, 5/0 blue |

## References
Every reference between records is either hard or soft. This decides what happens when the referenced record is deleted ([ADR 0010](../07-decisions/0010-deleted-references-and-cascade-restore.md)).

| Reference | Kind | When the referenced record is deleted |
|---|---|---|
| `ColonyPlacement.colonyId` | hard | Deleted with it (cascade) |
| `Inspection.colonyId` | hard | Deleted with it (cascade) |
| `Treatment.colonyId` | hard | Deleted with it (cascade) |
| `Reminder.colonyId` | hard | Deleted with it (cascade) |
| `HarvestEntry.batchId` | hard | Deleted with it (cascade) |
| `ColonyPlacement.hiveId` | soft | Kept; shown as "deleted hive" |
| `Inspection.hiveId` | soft | Kept; shown as "deleted hive" |
| `HarvestEntry.colonyId` | soft | Kept; shown as "deleted colony" and counted in totals |
| `Hive.apiaryId` | soft | Cleared on local deletion; after sync, a reference to a deleted apiary is shown as "no apiary" |

The parent of a record is the target of its hard reference.

## Deleting
- Deleting means setting `deletedAt` and increasing `version`. The record stays as a tombstone.
- A cascade gives the parent and all records deleted with it the same `deletedAt`. This is how a cascade is recognised later (see [sync format](../04-architecture/sync-format.md#cascade-restore)).
- Deleting a colony also deletes its placements, inspections, treatments and reminders, each as its own tombstone. Harvest entries keep their `colonyId` and show "deleted colony", so harvest totals stay correct.
- Deleting a harvest batch also deletes its entries.
- Deleting an apiary removes the link from its hives (`apiaryId` becomes empty). The hives themselves are kept.
- A hive can only be deleted when it has no open placement. Its closed placements and the inspections that reference it are kept and show "deleted hive".
- A live record whose parent is deleted can only arise through sync. It stays hidden and is listed in the sync notice; it does not bring the parent back.
- If a deletion of a parent is cancelled by a later change during sync, the records deleted in the same cascade come back with it (see [sync format](../04-architecture/sync-format.md#cascade-restore)).

## Device-Local Data (not synced)
These live on each device, never in the sync file. They are kept in two stores:

- **Settings** (`settings`): the beekeeper's choices. Android's backup and the transfer to a new phone carry them, together with the database.
- **Device state** (`device`): what identifies this device to the sync. It is excluded from Android's backup and from the transfer to a new phone (SY-21, [ADR 0026](../07-decisions/0026-android-backup-without-device-state.md)).

| Setting | Store | Notes |
|---|---|---|
| Device ID | Device state | Random UUID created on first use |
| Season default intervals | Settings | Periods, each with a start day (day and month) and an interval of 1–60 days. A period applies until the day before the next start day; the last one runs over the year end. 1 to 12 periods with different start days, never 29 February. Default: from 1 April 7 days, from 1 August 14 days. Editable ([ADR 0016](../07-decisions/0016-season-periods-by-start-date.md)). Stored as text, e.g. `04-01:7,08-01:14`; an unreadable value falls back to the default. |
| Reminder time of day | Settings | When due notifications are shown. Default 08:00 (RM-31). |
| Label page layout | Settings | Label width and height, page margin and gap between labels, in whole mm. Columns and rows are not stored: as many labels as fit on A4 (210 × 297 mm). Default: labels 60 × 65 mm, margin 10 mm, gap 0 mm, which gives 3 × 4 labels edge to edge (QR-11, QR-17). Label sides 20–200 mm, margin and gap 0–50 mm; at least one label must fit (QR-14). |
| Theme mode | Settings | Like the system, light or dark. Default like the system (LF-09). |
| Wallpaper colours | Settings | Use Android's dynamic colours instead of the honey colours. Default off (LF-01). |
| Sync folder | Device state | Persisted SAF folder URI. Empty until chosen. |
| Last successful sync | Device state | For the status display only. The 180-day notice uses this device's `lastSyncAt` in the sync file. |
| Sync notices | Device state | The notices of the last sync and whether they were seen (SY-20). |
| Error log | Own file | Errors and the trail of the last actions (ER-01–ER-08). A file in the app's no-backup folder, so Android's backup leaves it out; at most 200 errors of the last 30 days and 50 actions. An unreadable file is replaced with an empty log. |
| Synced version per record | Database | `syncedVersion`: the record's `version` after the last successful sync. A column of each record in the local database, not a setting. Used to detect concurrent edits (see [sync format](../04-architecture/sync-format.md#merge)). |

If a store's file is damaged and cannot be read, it is replaced with an empty one. Every setting in it then falls back to its default; for the device state this means a new device ID (harmless, as after a reinstall, see [sync format](../04-architecture/sync-format.md#device-id)) and a sync folder to be chosen again. Records in the database are not affected.

Apps updated from a version before 0.8.0 kept everything in the settings store. The update moves the sync folder, the last sync and the notices into the device state. The old device ID is not moved: a settings file restored from an old backup may carry the ID of another phone, so the device takes a new ID once.

## Changes Planned for M12 and M13
Agreed on 2026-11-02 ([large operations](../02-features/large-operations.md), [working at the apiary](../02-features/working-at-the-apiary.md)). The app has not been released, so the database is changed without migrations of user data. The sections above describe the model up to 0.10.

| Change | Milestone | Details |
|---|---|---|
| `Colony.name` optional | M12, done | Database version 2 with a migration; the display name is the name, else the current hive's number, else "Colony without name" (LO-08, [ADR 0034](../07-decisions/0034-colony-known-by-its-hive.md)) |
| `Person` | M13, done | New synced record: `name` (1–60 characters), `active` (boolean). Not an account (WA-01) |
| `HiveStay` | M13, done | New synced record: `hiveId` (hard), `apiaryId` (soft), `from` (date), `to` (date or empty). Stays of one hive do not overlap but may share the move day; at most one open stay per hive (WA-11, [ADR 0037](../07-decisions/0037-hive-apiary-history.md)) |
| `Hive.apiaryId` removed | M13, done | Replaced by the open `HiveStay`: no longer stored with the hive (database version 4 converts it into a stay) nor in the sync file (format 3). In the app, `Hive.apiaryId` stays as the current apiary, read by the repository from the open stay; it changes only by a migration (WA-13) |
| `Reminder` becomes `Task` | M13, done | Fields of Reminder plus `apiaryId` (soft) and `personId` (soft); a task names a colony or an apiary or neither (WA-03, [ADR 0035](../07-decisions/0035-reminders-become-tasks.md)). Database version 3 renames the table `reminder` to `task`; sync format 3 |
| `personId` on Inspection and Treatment | M13, done | Soft reference, optional; pre-filled with the device's person (WA-02) |
| This device's person | M13, done | Device state, not in the backup (WA-02) |
| "Mine" filter | M13, done | Device setting (WA-04) |

## Open Questions
Open points about the data model are collected in [open questions](../08-delivery/open-questions.md).
