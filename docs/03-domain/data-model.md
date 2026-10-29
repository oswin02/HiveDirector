# HiveDirector – Data Model

As of: 2026-10-20. Status: draft for review.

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

A record with `deletedAt` set is a tombstone. Tombstones are hidden in the UI and removed permanently 180 days after `deletedAt`.

## Value Conventions
- **Dates** without a time of day (inspection date, harvest date) are `LocalDate`.
- **Points in time** (`updatedAt`, `deletedAt`) are UTC `Instant`.
- **Weights** are whole grams (`Int`). The UI shows kg.
- **Scales** (colony strength, food stores) are integers from 1 (very weak or very low) to 5 (very strong or plenty). A missing value means "not assessed".
- **Enums** are stored by a stable code (`ACTIVE`, `SWARM`, …). Codes are never renamed. New codes may be added.
- **Text** fields are trimmed. An empty string is stored as `null`.
- Most fields other than the identifying ones are optional, so a quick inspection at the hive can be saved with just a date.

## Entities

### Apiary
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | |
| `locationText` | String | no | Address or description |
| `latitude`, `longitude` | Double | no | Both set or both empty |
| `notes` | String | no | |

### Hive
| Field | Type | Required | Notes |
|---|---|---|---|
| `number` | String | yes | Human-readable, e.g. `V-2026-014`. Must not contain `\|`. |
| `name` | String | no | Shown on the label next to the QR code. Falls back to `number`. |
| `apiaryId` | UUID | no | |
| `status` | HiveStatus | yes | `ACTIVE`, `RETIRED` |
| `notes` | String | no | |

- The QR code is not stored. It is generated from `number` and `id` in the format `HD|<number>|<id>` (see requirements).
- `number` is unique among live hives on the device; saving a duplicate is rejected. Duplicates can still arise from sync. They are shown as a warning and never block scanning, because scanning uses the UUID.
- A hive with an open placement cannot be set to `RETIRED` or deleted.
- Whether a hive is occupied or empty is not stored; it follows from its placements.
- No colony can be placed in a `RETIRED` hive.

### Colony
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | |
| `origin` | ColonyOrigin | no | `SWARM`, `SPLIT`, `PURCHASED`, `PACKAGE`, `OTHER` |
| `originNotes` | String | no | E.g. the mother colony or the seller |
| `queenYear` | Int | no | Year the queen hatched |
| `queenMarked` | Boolean | no | |
| `queenNotes` | String | no | Breed, line, clipped wing |
| `status` | ColonyStatus | yes | `ACTIVE`, `DEAD`, `MERGED`, `SOLD`, `ABSCONDED` |
| `inspectionIntervalDays` | Int | no | Overrides the season default. Range 1–60. |
| `notes` | String | no | |

- The queen marking colour follows from `queenYear` with the international colour code. It is calculated, not stored.
- Only `ACTIVE` colonies get inspection reminders.

### ColonyPlacement
Records that a colony lives in a hive, and keeps the history when it moves.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | |
| `hiveId` | UUID | yes | |
| `from` | LocalDate | yes | |
| `to` | LocalDate | no | Empty while the colony is still in this hive |

- A colony has at most one open placement (without `to`). A hive has at most one open placement.
- Moving a colony closes the old placement and opens a new one on the same day, in one transaction.
- When a colony leaves the `ACTIVE` status, its open placement is closed.
- If sync produces two open placements for the same colony or hive, the app shows a notice and asks the user to resolve it. It does not guess.

### Inspection
| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | |
| `hiveId` | UUID | no | The hive at the time of the inspection, copied when saving |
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
| `date` | LocalDate | yes | Start of the treatment |
| `product` | String | yes | As written on the package |
| `dose` | String | no | Free text, e.g. "50 ml" |
| `withdrawalDays` | Int ≥ 0 | yes | Taken from the product label by the user. The app never suggests a value. |
| `notes` | String | no | |

### HarvestBatch
| Field | Type | Required | Notes |
|---|---|---|---|
| `code` | String | yes | Batch code printed on the jars, e.g. `2026-07-A`. Unique among live batches on the device; saving a duplicate is rejected. |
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
| Next inspection due | Date of the latest inspection + `inspectionIntervalDays` of the colony, or the season default for today's date if empty. Without any inspection: the date of the colony's first placement + interval. |
| End of withdrawal period | Treatment `date` + `withdrawalDays`. The app reminds the user on this date. |
| Batch total | Sum of `amountGrams` of the batch's entries |
| Queen marking colour | From `queenYear`: years ending in 1/6 white, 2/7 yellow, 3/8 red, 4/9 green, 5/0 blue |

## Deleting
- Deleting means setting `deletedAt` and increasing `version`. The record stays as a tombstone.
- Deleting a colony also deletes its placements, inspections, treatments and reminders, each as its own tombstone. Harvest entries keep their `colonyId` and show "deleted colony", so harvest totals stay correct.
- Deleting a harvest batch also deletes its entries.
- Deleting an apiary removes the link from its hives (`apiaryId` becomes empty). The hives themselves are kept.
- A hive can only be deleted when it has no open placement.
- A live record whose parent is deleted can only arise through sync. It stays hidden and is listed in the sync notice; it does not bring the parent back.

## Device-Local Data (not synced)
These live in the app's settings on each device, not in the sync file.

| Setting | Notes |
|---|---|
| Device ID | Random UUID created on first launch |
| Season default intervals | E.g. 7 days from April to July, 14 days otherwise. Editable. |
| Reminder time of day | When due notifications are shown, e.g. 08:00 |
| Label sheet layout | Columns, rows, label size, margins, gaps |
| Sync folder | Persisted SAF folder URI |
| Last successful sync | For the status display only. The 180-day notice uses this device's `lastSyncAt` in the sync file. |
| Synced version per record | `syncedVersion`: the record's `version` after the last successful sync, stored next to each record. Used to detect concurrent edits (see [sync format](../04-architecture/sync-format.md#merge)). |

## Open Questions
Open points about the data model are collected in [open questions](../08-delivery/open-questions.md).
