# HiveDirector – Data Model

As of: 2026-12-15. Status: binding; the honey removal of M19 is in place. The label size and prefix per type and the container types of M20 are in place (database version 8). The tasks of containers of M22 are in place (database version 9). The attachments of M24, the vehicles, hours and trips of M25 and the honey quality of M26 are in place (database version 12). The contacts of the apiaries of M29 are in place (database version 13). The stock, money and sales records of M27 are in place (database version 14). The queens of M28 replace the queen fields of the colony (database version 15). The skipped inspection of the colony (RM-42) is in place (database version 24). The feedings of M35 are in place (database version 26). The calendar events of M37 are in place (database version 27). The records of queen rearing of M43 are in place (database version 28). Home as start or destination of a trip (VL-10) is in place (database version 29).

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
    Hive ||--o{ HiveStay : "hiveId"
    Apiary |o..o{ HiveStay : "apiaryId"
    Hive ||..o{ ColonyPlacement : "hiveId"
    Colony ||--o{ ColonyPlacement : "colonyId"
    Colony ||--o{ QueenAssignment : "colonyId"
    Queen ||..o{ QueenAssignment : "queenId"
    Colony ||--o{ NeedleTest : "colonyId"
    Colony ||--o{ SugarTest : "colonyId"
    Colony ||--o{ BreedingAssessment : "colonyId"
    Colony ||--o{ ColonyFormation : "colonyId"
    Colony ||--o{ Feeding : "colonyId"
    Colony |o..o{ ColonyFormation : "motherColonyId"
    Queen |o..o{ ColonyFormation : "queenId"
    Queen |o..o{ Queen : "motherId, fatherQueenId"
    Queen ||--o{ KoerungResult : "queenId"
    Colony ||--o{ Inspection : "colonyId"
    Colony ||--o{ CombChange : "colonyId"
    Hive |o..o{ CombChange : "hiveId"
    Person |o..o{ CombChange : "personId"
    Hive |o..o{ Inspection : "hiveId"
    Colony ||--o{ Treatment : "colonyId"
    Colony |o--o{ Task : "colonyId"
    Apiary |o..o{ Task : "apiaryId"
    HarvestContainer |o..o{ Task : "containerId"
    Person |o..o{ Task : "personId"
    Colony |o--o{ CalendarEvent : "colonyId"
    Apiary |o..o{ CalendarEvent : "apiaryId"
    RearingSeries ||--o{ RearingCell : "seriesId"
    RearingSeries |o..o{ Task : "rearingSeriesId"
    RearingSeries |o..o{ Queen : "rearingSeriesId"
    RearingSeries |o..o{ ColonyFormation : "rearingSeriesId"
    MatingStation |o..o{ RearingSeries : "matingStationId"
    Queen |o..o{ RearingSeries : "breederQueenId"
    Colony |o..o{ RearingSeries : "starterColonyId, finisherColonyId"
    Hive |o..o{ RearingCell : "hiveId"
    Queen |o..o{ RearingCell : "queenId"
    Person |o..o{ Inspection : "personId"
    Person |o..o{ Treatment : "personId"
    HarvestBatch ||--o{ HarvestEntry : "batchId"
    Colony |o..o{ HarvestEntry : "colonyId"
    OwnHiveType |o..o{ Hive : "ownTypeId"
    Colony ||..o{ HarvestRemoval : "colonyId"
    Person |o..o{ HarvestRemoval : "personId"
    HarvestBatch ||--o{ HarvestExtraction : "batchId"
    HarvestBatch ||--o{ HarvestAnalysis : "batchId"
    HarvestBatch ||--o{ HarvestFilling : "batchId"
    HarvestBatch ||--o{ HarvestLiquefaction : "batchId"
    HarvestAnalysis ||--o{ Attachment : "analysisId"
    Person |o..o{ HarvestExtraction : "personId"
    Person |o..o{ HarvestCleaning : "personId"
    HarvestExtraction |o..o{ HarvestRemoval : "extractionId"
    HarvestContainer |o..o{ HarvestBatch : "containerId"
    ContainerType |o..o{ HarvestContainer : "typeId"
    Person |o..o{ Template : "personId"
    Inspection ||--o{ Attachment : "inspectionId"
    MedicinePurchase ||--o{ Attachment : "purchaseId"
    MedicinePurchase |o..o{ Treatment : "purchaseId"
    Contact |o..o{ Apiary : "contactId"
    Person ||..o{ TimeEntry : "personId"
    Apiary |o..o{ TimeEntry : "apiaryId"
    Colony |o..o{ TimeEntry : "colonyId"
    Person ||..o{ Trip : "personId"
    Vehicle ||..o{ Trip : "vehicleId"
    Apiary |o..o{ Trip : "fromApiaryId, toApiaryId"
    StockItem ||--o{ StockBooking : "itemId"
    StockItem |o..o{ HarvestFilling : "jarItemId, lidItemId, labelItemId"
    BookingSubcategory |o..o{ Booking : "subcategoryId"
    Booking ||--o{ Attachment : "bookingId"
    KoerungResult ||--o{ Attachment : "koerungId"
    StockBooking |o..o{ Booking : "stockBookingId"
    Customer |o..o{ Sale : "customerId"
    Sale ||--o{ SaleLine : "saleId"
    Product |o..o{ SaleLine : "productId"
    HarvestBatch |o..o{ SaleLine : "batchId"
    HarvestBatch |o..o{ HoneyCorrection : "batchId"
```

### Apiary
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | |
| `locationText` | String | no | Address or description |
| `latitude`, `longitude` | Double | no | Both set or both empty. Latitude −90 to 90, longitude −180 to 180. |
| `contactId` | UUID | no | The [contact](#contact) who owns or lets the land (AC-05) |
| `notes` | String | no | |

### Contact
The owner of the land under one or more apiaries (AC-01). Lives in the beekeeping file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–60 characters after trimming |
| `phone` | String | yes | At least 3 digits; digits, spaces and `+ - ( ) /`; at most 30 characters |
| `notes` | String | no | |

### Hive
| Field | Type | Required | Notes |
|---|---|---|---|
| `number` | String | yes | Human-readable, e.g. `V-2026-014`. 1–32 characters after trimming; entered with at most 20 (QR-41). Must not contain `\|`. |
| `name` | String | no | Shown on the label above the QR code. Falls back to `number`. Entered with at most 20 characters (QR-41). |
| `status` | HiveStatus | yes | `ACTIVE`, `RETIRED` |
| `type` | HiveType | no | Predefined type: `DADANT`, `ZANDER`, `DEUTSCH_NORMALMASS`, `LANGSTROTH`, `NUCLEUS_BOX`, `MATING_NUC` (HT-02, [ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md)). Never together with `ownTypeId`. |
| `ownTypeId` | UUID | no | An [own type](#ownhivetype) of the operation (HT-01). Never together with `type`. |
| `notes` | String | no | |

- The QR code is not stored. It is generated from `number` and `id` as the link `https://hivedirector.app/h/<id>?n=<number>` (QR-01, [ADR 0038](../07-decisions/0038-qr-code-is-a-link.md)).
- Where the hive stands is not stored with it: the current apiary is the one of its open [stay](#hivestay) (WA-11). It changes only by a migration (WA-12, WA-13).
- `number` is unique among live hives on the device, ignoring case; saving a duplicate is rejected. Duplicates can still arise from sync. They are shown as a warning and never block scanning, because scanning uses the UUID.
- A hive with an open placement cannot be set to `RETIRED` or deleted. A hive with only closed placements can be deleted; its history stays (see [deleting](#deleting)).
- Whether a hive is occupied or empty is not stored; it follows from its placements.
- No colony can be placed in a `RETIRED` hive.

### HiveStay
A hive standing at an apiary; together the stays are the hive's history of apiaries (WA-11, [ADR 0037](../07-decisions/0037-hive-apiary-history.md)).

| Field | Type | Required | Notes |
|---|---|---|---|
| `hiveId` | UUID | yes | |
| `apiaryId` | UUID | yes | |
| `from` | LocalDate | yes | Not in the future |
| `to` | LocalDate | no | Empty while the hive stands there. Not before `from`. |

- A hive has at most one open stay. Stays of one hive do not overlap; they share at most the move day.
- A migration closes the open stays of the chosen hives on its date and opens new ones at the target, in one transaction; all hives move or none (WA-12).
- A new hive with an apiary gets an open stay from today.
- If sync produces two open or overlapping stays for one hive, the app shows a notice and does not guess, as for placements.

### Colony
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | no | Optional since M12; without it the colony is shown by its hive's number (LO-08, [ADR 0034](../07-decisions/0034-colony-known-by-its-hive.md)) |
| `origin` | ColonyOrigin | no | `SWARM`, `SPLIT`, `PURCHASED`, `PACKAGE`, `OTHER` |
| `originNotes` | String | no | E.g. the mother colony or the seller |
| `status` | ColonyStatus | yes | `ACTIVE`, `DEAD`, `MERGED`, `SOLD`, `ABSCONDED` |
| `inspectionIntervalDays` | Int | no | Overrides the season default. Range 1–60. |
| `inspectionSkippedOn` | LocalDate | no | RM-42: the day the colony's due inspection was last skipped; counts like an inspection date for the next due date. Not set until a skip. |
| `breedingExclusion` | BreedingExclusion | no | `CHALKBROOD`, `STONEBROOD`, `OTHER`: the colony is excluded from breeding (BT-12). Empty when it is not. |
| `notes` | String | no | |

- Up to database version 14 the colony carried `queenYear`, `queenMarked` and `queenNotes`. Since M28 the queen is a [record of her own](#queen) and the colony's queen is the one of its open [assignment](#queenassignment) ([ADR 0072](../07-decisions/0072-queen-as-a-record-of-its-own.md)).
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

### Queen
A queen with her pedigree (M28, [queens and breeding](../02-features/queens-and-breeding.md), [ADR 0072](../07-decisions/0072-queen-as-a-record-of-its-own.md)). Lives in the beekeeping file; she stays when her colony is deleted.

| Field | Type | Required | Notes |
|---|---|---|---|
| `studbookNumber` | String | no | Up to 30 characters. Unique among the live queens, ignoring case and spaces (QN-04). |
| `year` | Int | no | Year the queen hatched, 2000 to the current year. Determines the marking colour (QN-02), calculated, not stored. |
| `marked` | Boolean | no | |
| `clipped` | Boolean | no | |
| `breed` | QueenBreed | no | `CARNICA`, `BUCKFAST`, `LIGUSTICA`, `MELLIFERA`, `OTHER` |
| `line` | String | no | Up to 60 characters |
| `origin` | QueenOrigin | no | `OWN_REARING`, `BREEDER`, `MATING_STATION`, `PURCHASED`, `SWARM`, `UNKNOWN` |
| `status` | QueenStatus | yes | `ACTIVE`, `REPLACED`, `DEAD`, `SOLD`, `LOST`; starts as `ACTIVE` (QN-03) |
| `statusDate` | LocalDate | no | The day of the last status change; not in the future |
| `motherId` | UUID | no | An own queen (soft reference). Not the queen herself or one of her descendants (QN-05). |
| `motherText` | String | no | A mother from outside, up to 60 characters. Not together with `motherId`. |
| `father` | QueenFather | no | `QUEEN`, `DRONE_COLONY`, `UNKNOWN` (QN-06) |
| `fatherQueenId` | UUID | no | An own queen as the father's source (soft reference); only with `QUEEN` or `DRONE_COLONY` |
| `fatherText` | String | no | Up to 60 characters; not together with `fatherQueenId` |
| `mating` | QueenMating | no | `MATING_STATION`, `OWN_STAND`, `INSEMINATION` (QN-07) |
| `matingPlace` | String | no | Name of the mating station, up to 60 characters; only with `MATING_STATION` |
| `matingDate` | LocalDate | no | Not in the future; only with a `mating` |
| `notes` | String | no | |
| `rearingSeriesId` | UUID | no | Soft reference: the rearing series the queen was made from (RS-17, RS-19); kept when the queen is changed |

- A new or changed queen needs a `year` or a `studbookNumber` (QN-01). A queen taken over from the colony fields may have neither until she is next saved.
- The pedigree is the chain of `motherId`, up to 5 generations; a `motherText` or a mother that is not there ends it (QN-08).

### QueenAssignment
A queen heading a colony from `from` until `to` (QN-10). The colony is the parent: deleting the colony deletes its assignments, the queen stays.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the parent |
| `queenId` | UUID | yes | Soft reference; deleting a queen deletes her assignments with her |
| `from` | LocalDate | yes | Not in the future |
| `to` | LocalDate | no | Empty while the queen heads the colony. Not before `from`. |

- A colony has at most one open assignment, a queen at most one. Assigning a queen closes the colony's open assignment and the queen's own open one on the new start date, in one transaction (QN-10, QN-12).
- The queen of a colony on a date is the one whose assignment covers it, `to` not included; on a change day the new one applies. With two after a sync, the one with the latest start applies (QN-14, QN-18).
- **Taken over from the colony (database version 15, sync format 14, QN-15):** every live colony with `queenYear`, `queenMarked` or `queenNotes` gets a queen with `year`, `marked` and `notes` from them, status `ACTIVE`, and an open assignment. The assignment starts at the earliest `from` of the colony's live placements, or else on the UTC date of the colony's `updatedAt`, because a colony has no creation date. Both records take `version` 1, `updatedAt` and `updatedBy` from the colony, and their ids are derived from the colony's id, so every device that converts the same colony creates the same records.

### NeedleTest
A needle test of a colony (BT-09). The colony is the parent: deleting the colony deletes its tests.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `cellsTested` | Int | yes | 1 or more; the form proposes 100 |
| `cellsCleared` | Int | yes | Cells completely cleared after 24 hours; 0 to `cellsTested` |

- The percentage cleared is calculated, not stored.
- The queen of a test is the one assigned to the colony on `date` (QN-14, BT-11); it is not stored.

### BreedingAssessment
The yearly breeding assessment of a colony (BT-06). The colony is the parent: deleting the colony deletes its assessments.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the parent |
| `year` | Int | yes | The year of the in-wintering; 2000 to the current year. One assessment per colony and year. |
| `springDevelopment` | TraitScore | no | Frühjahrsentwicklung, 1 to 4 in half steps |
| `earlyFlowStrength` | TraitScore | no | Colony strength at the start of the early flow, 1 to 4 in half steps |
| `winteringIn` | Int 0–30 | no | Occupied bee streets (Wabengassen) at the in-wintering |
| `winteringOut` | Int 0–30 | no | Occupied bee streets at the out-wintering in the spring after `year` |

- The id is derived from the colony's id and the year (`UUID.nameUUIDFromBytes("hivedirector-breeding-assessment:$colonyId:$year")`), so two devices that create the assessment of the same colony and year create the same record and merge into one (BT-06, QN-18).
- **Winter hardiness quotient** (BT-07): `winteringOut / winteringIn`, calculated and not stored; the score is the nearest of 4 (1.0), 3 (0.75), 2 (0.5) and 1 (0.25 or less).

### KoerungResult
The result of a Körung (the assessment of a queen's bees, by a Körstelle or by the beekeeper) of a queen (KO-01, KO-02). The queen is the parent: deleting the queen deletes her results.

| Field | Type | Required | Notes |
|---|---|---|---|
| `queenId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `kind` | enum | yes | `FULL`, `PARTIAL_1`, `PARTIAL_2` |
| `workers` | Int | no | Individuals of the sample "workers"; 1 or more |
| `drones` | Int | no | Individuals of the sample "drones"; 1 or more |
| `cubitalIndexHundredths` | Int | no | Mean cubital index in hundredths (2.35 is 235), 0 or more; the app only stores it |
| `hantelIndexHundredths` | Int | no | Mean hantel index, as above |
| `discoidalShiftHundredths` | Int | no | Mean discoidal shift in hundredths, −100 to 100 (the shift of one wing is −1, 0 or +1) |
| `counts` | map of counter code to Int | no | The individuals counted per class, 0 or more each; see below |

- **Counters** (`counts`, stored as text `CODE=n;CODE=n` in the database and as a JSON object in the sync file; a missing code is not counted): workers' hair length `HAIR_SHORT`, `HAIR_MEDIUM`, `HAIR_LONG`; workers' felt band `FELT_BROAD` (F), `FELT_EQUAL` (ff), `FELT_NARROW` (f); workers' shell marks `WORKER_MARK_OE`, `WORKER_MARK_E`, `WORKER_MARK_R`; drones' shell marks `DRONE_MARK_OE`, `DRONE_MARK_E`, `DRONE_MARK_R`; workers' hair colour `COLOUR_GREY`, `COLOUR_YELLOW`, `COLOUR_BROWN`, `COLOUR_BLACK`.
- The shares (percent) are calculated, not stored (KO-04): the count of a class divided by the sum of the counts of its trait. The sum of the counts of one trait cannot exceed the individuals of its sample when that is given (`workers`, `drones`).
- The attachment (KO-05) is added with the sync format that follows; until then a result has none.

### ColonyFormation
How a colony was formed (CF-09): a split, a swarm caught, a purchase or a merge. The formed colony is the parent; for a merge it is the colony that stays.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the formed colony, the parent |
| `kind` | enum | yes | `BROOD_SPLIT`, `FLYING_SPLIT`, `ARTIFICIAL_SWARM`, `SHAKEN_SWARM`, `SWARM_CAUGHT`, `PURCHASED`, `PACKAGE`, `MERGE` |
| `date` | LocalDate | yes | Not in the future |
| `motherColonyId` | UUID | no | Soft reference: the colony it was formed from, or for a merge the colony that was merged in. Required for a split and a merge. |
| `broodFrames` | Int | no | Brood combs taken, 0 to 30; only for a split |
| `foodFrames` | Int | no | Food combs taken, 0 to 30; only for a split |
| `queenGiven` | enum | yes | `CELL`, `QUEEN`, `NONE` (CF-06) |
| `queenId` | UUID | no | Soft reference: the queen given, only with `QUEEN` |
| `rearingSeriesId` | UUID | no | Soft reference to the series of the queen cell, only with `CELL` (RS-32); kept when the formation is changed |
| `source` | String | no | Up to 60 characters: from whom or where, for `PURCHASED` and `PACKAGE` |
| `notes` | String | no | |

- The kind, the mother colony and the queen do not change after saving (CF-13).
- The origin of the formed colony (`Colony.origin`) is set from the kind when the colony is made (CF-03); the record does not replace it.

### RearingSeries
One round of grafting ([queen rearing](../02-features/queen-rearing.md), RS-01). Lives in the beekeeping file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1 to 40 characters |
| `graftDate` | LocalDate | yes | May be in the future |
| `breederQueenId` | UUID | no | Soft reference: an own queen |
| `breederText` | String | no | Up to 60 characters; not together with `breederQueenId` |
| `starterColonyId` | UUID | no | Soft reference |
| `finisherColonyId` | UUID | no | Soft reference; may equal the starter |
| `grafted`, `accepted`, `capped`, `hatched`, `laying` | Int | no | 0 or more, none above the nearest earlier one entered (RS-12); `grafted` 1 to 500 when entered in the form; `laying` is not stored while the series has mating nucs (RS-16) |
| `steps` | list | yes | Per step of RS-05, in the order of the table: the step code (`RearingStep`), the day (−60 to +60) and whether it is on. The day counts from `graftDate`; for `FROM_STATION` it counts from `TO_STATION` (RS-28). Stored as text `CODE:day:1;CODE:day:0` in the database and as an array of objects in the sync file. |
| `matingStationId` | UUID | no | Soft reference (RS-27) |
| `matingStationName` | String | no | Copied from the station, up to 60 characters; the mating place of its queens (RS-27, RS-30) |
| `droneColony` | String | no | Copied from the station, up to 30 characters |
| `cancelledDate` | LocalDate | no | Not in the future (RS-08) |
| `notes` | String | no | |

### RearingCell
A mating nuc of a series (RS-14). The series is the parent.

| Field | Type | Required | Notes |
|---|---|---|---|
| `seriesId` | UUID | yes | Hard reference: the parent |
| `hiveId` | UUID | no | Soft reference: a hive of the type mating nuc |
| `label` | String | no | Up to 20 characters; exactly one of `hiveId` and `label` |
| `givenDate` | LocalDate | no | The day the cell or queen was given; not in the future |
| `outcome` | enum | yes | `OPEN`, `LAYING`, `FAILED` |
| `queenId` | UUID | no | Soft reference: the queen made from this nuc (RS-18) |

`RearingStep` (RS-05): `DRONES`, `FINISHER_PREPARE`, `STARTER_PREPARE`, `GRAFT`, `ACCEPTANCE`, `CAPPING`, `CELLS_OUT`, `EMERGENCE`, `TO_STATION`, `FROM_STATION`, `LAYING`. `Task`, `Queen` and `ColonyFormation` refer to a series with `rearingSeriesId` (see there).

### MatingStation
A mating station as typed by the beekeeper (RS-23). Lives in the beekeeping file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1 to 60 characters |
| `number` | String | no | Up to 10 characters |
| `droneColony` | String | no | Stud-book number, up to 30 characters |
| `droneLine` | String | no | Up to 60 characters |
| `seasonStart`, `seasonEnd` | LocalDate | no | End not before start |
| `openings` | list | yes | 0 to 4 of weekday (ISO, 1 = Monday to 7 = Sunday), from, to (`HH:mm`); `to` after `from`. Stored as text `6@07:00-09:00;3@18:00-19:30` in the database. |
| `openingDates` | list | yes | 0 to 20 of date, from, to; `to` after `from`. Stored as text `2027-06-03@17:00-18:30` in the database. |
| `meetingPoint` | String | no | Up to 120 characters |
| `feeCents` | Int | no | Per mating nuc, 0 or more |
| `wardenName`, `wardenPhone` | String | no | Personal data of a third person (AC-15) |
| `notes` | String | no | Rules and notes |

### SugarTest
A powdered sugar test of a colony (BT-10). The colony is the parent.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `grossWeightTenths` | Int | yes | Container with bees in tenths of a gram (1524 = 152.4 g), above 0. The guide's example needs one decimal place, so this is an exception to the whole grams above. |
| `emptyWeightTenths` | Int | yes | Empty container in tenths of a gram, 0 or more; not above `grossWeightTenths` |
| `mites` | Int | yes | 0 or more |

- Bee weight = `grossWeightTenths` - `emptyWeightTenths`; bees = bee weight / 10 g x 100, rounded to a whole number; infestation in percent = mites / bees x 100, rounded to one place. All calculated, not stored. A bee weight of 0 has no infestation.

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
| `gentleness` | TraitScore | no | Sanftmut, BT-01 |
| `calmness` | TraitScore | no | Wabensitz, BT-01 |
| `swarmTendency` | TraitScore | no | Schwarmtrieb, BT-01; 4 means no queen cells |
| `personId` | UUID | no | Who inspected (WA-02); a new inspection gets this device's person |
| `notes` | String | no | |

- **TraitScore** (BT-01): 1 to 4 in steps of 0.5, stored as the whole number of half points (2 to 8) so no fractions are saved or compared. 4 is the best.
- **Breeding year** (BT-04, BT-05): the calendar year of the inspection's `date`. The season periods of the inspection interval ([Colony](#colony)) are another thing.
- Per colony and breeding year the app calculates, not stores: the average of `gentleness` and of `calmness` over the inspections that have it, rounded to one place, with the number of those inspections; and the swarm tendency as the lowest `swarmTendency` of the inspections whose `queenCells` is neither `EMERGENCY` nor `SUPERSEDURE` (guide 2.6).

- **Yield** (BT-08): per colony and calendar year the sum of the `amount` of its live `HarvestRemoval` records in grams, shown in kg; the average is taken over the colonies with at least one removal that year; the quotient is yield / average, two places. Calculated, not stored.

### CombChange
Combs and boxes given (+) and taken (−) at a colony, as on a hive card (CB-02, [combs and boxes](../02-features/combs-and-boxes.md)). The colony is the parent.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the parent |
| `hiveId` | UUID | no | The hive of the colony's placement on `date`, as for the inspection (CB-03) |
| `date` | LocalDate | yes | Not in the future |
| `combsChange`, `foundationChange`, `broodCombsChange`, `foodCombsChange`, `droneFramesChange`, `honeySupersChange` | Int −30–30 | no | Combs, foundation, brood combs, food combs, drone frames and honey supers given (+) or taken (−); 0 is stored as empty |
| `droneBroodCut` | Boolean | yes | The drone brood was cut out (CB-02) |
| `personId` | UUID | no | Who did it (WA-02); a new record gets this device's person |
| `notes` | String | no | |

- At least one change is not 0 or `droneBroodCut` is true.
- The honey supers and drone frames of a colony are the sums of `honeySupersChange` and `droneFramesChange` over its live records (CB-07). Calculated, not stored.
- The record made from the combs of an inspection (CB-08) has the id `UUID.nameUUIDFromBytes("comb-change:" + inspectionId)` (a version 3 UUID), version 1 and the `updatedAt` and `updatedBy` of the inspection, so every device makes the same record.

### Feeding
Feed given to a colony (FD-04, [feeding](../02-features/feeding.md)). The colony is the parent.

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Hard reference: the parent |
| `hiveId` | UUID | no | The hive of the colony's placement on `date`, as for the inspection (FD-05) |
| `date` | LocalDate | yes | Not in the future |
| `feed` | FeedKind | yes | `SYRUP_1_1`, `SYRUP_3_2`, `INVERT_SYRUP`, `FONDANT`, `HONEY`, `POLLEN_SUBSTITUTE`, `OTHER` (FD-01) |
| `unit` | FeedUnit | yes | `LITRE` or `KILOGRAM`; follows from `feed`, chosen only for `OTHER` (FD-02) |
| `product` | String | no | Up to 40 characters, e.g. the brand |
| `amountMilli` | Int 1–100000 | no | Thousandths of the unit (millilitres or grams); entered with up to two decimals, so a multiple of 10 |
| `personId` | UUID | no | Who fed (WA-02); a new feeding gets this device's person |
| `notes` | String | no | |

- The totals per year and unit (FD-10) and per feed (FD-11) are sums over the live records. Calculated, not stored.

### Treatment
| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | |
| `date` | LocalDate | yes | Start of the treatment. Not in the future. |
| `endDate` | LocalDate | no | Last day of the treatment, for treatments over several days. Not before `date`; may be in the future. |
| `product` | String | yes | As written on the package |
| `dose` | String | no | Free text, e.g. "50 ml" |
| `withdrawalDays` | Int ≥ 0 | yes | Taken from the product label by the user. The app never suggests a value. |
| `personId` | UUID | no | Who treated (WA-02); a new treatment gets this device's person |
| `purchaseId` | UUID | no | The medicine purchase it came from (TR-03) |
| `notes` | String | no | |

### Attachment
A photo or receipt. The content is a file next to the sync file, see [ADR 0069](../07-decisions/0069-attachments-as-files-next-to-the-sync-file.md).

| Field | Type | Required | Notes |
|---|---|---|---|
| `inspectionId` | UUID | one of the five | The inspection a photo belongs to (PH-01) |
| `purchaseId` | UUID | one of the five | The medicine purchase a receipt belongs to (TR-02) |
| `analysisId` | UUID | one of the five | The honey analysis a lab report belongs to (HQ-06) |
| `bookingId` | UUID | one of the five | The booking a receipt belongs to (MO-05); such an attachment lives in the business file |
| `koerungId` | UUID | one of the five | The Körung result a Körung report belongs to (KO-05) |
| `kind` | AttachmentKind | yes | `PHOTO`, `RECEIPT`, `LAB_REPORT`, `KOERUNG_PAPER` |
| `hash` | String | yes | SHA-256 of the file, 64 hexadecimal characters; names the file |
| `mimeType` | String | yes | `image/jpeg` or `application/pdf` |
| `sizeBytes` | Int | yes | |
| `fileName` | String | no | Name of the chosen file, for PDFs in the register (TR-05) |
| `position` | Int ≥ 0 | yes | Order within the inspection or purchase |

At most 10 photos per inspection (PH-01), 5 receipts per purchase (TR-02) and 3 lab reports per analysis (HQ-06). 5 receipts per booking (MO-05). 3 Körung reports per result (KO-05). Exactly one of `inspectionId`, `purchaseId`, `analysisId`, `bookingId` and `koerungId` is set, matching `kind`.

### MedicinePurchase
| Field | Type | Required | Notes |
|---|---|---|---|
| `product` | String | yes | As written on the package |
| `activeIngredient` | String | no | |
| `batchNumber` | String | no | |
| `purchasedOn` | LocalDate | yes | Not in the future |
| `supplier` | String | no | |
| `quantity` | String | no | Free text, e.g. "2 × 10 strips" |
| `notes` | String | no | |

### HarvestBatch
| Field | Type | Required | Notes |
|---|---|---|---|
| `code` | String | yes | Batch code printed on the jars, e.g. `2026-07-A`. Unique among live batches on the device, ignoring case; saving a duplicate is rejected. |
| `date` | LocalDate | yes | Extraction date |
| `extractorName` | String | no | No longer asked; values of earlier versions stay |
| `honeyType` | String | no | E.g. spring honey, forest honey |
| `containerId` | UUID | no | Soft reference to the container (HV-26); kept after the container is emptied or deleted |
| `emptiedOn` | LocalDate | no | The day the container was emptied (HV-27) |
| `qualityClass` | QualityClass | no | `BLOSSOM`, `HONEYDEW`, `CHESTNUT`, `HEATHER`, `LINDEN`, `LOW_ENZYME` (HQ-01); empty uses the general limits |
| `qualityMark` | Boolean | yes | The batch is meant for the Qualitätszeichen Südtirol (HQ-01); default false |
| `notes` | String | no | |

### HarvestEntry
| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | |
| `colonyId` | UUID | no | Empty when the amount is recorded for the whole extractor |
| `amountGrams` | Int > 0 | yes | |

- The batch total is the sum of its entries. It is calculated, not stored.
- A batch can mix entries with and without a colony.

### Task
Created by the user; up to 0.11 called Reminder ([ADR 0035](../07-decisions/0035-reminders-become-tasks.md)). Inspection due dates and ends of withdrawal periods are calculated, never stored (see below).

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | no | The colony the task is about |
| `apiaryId` | UUID | no | The apiary the task is about |
| `containerId` | UUID | no | The honey container the task is about (HV-30); a task names at most one of `colonyId`, `apiaryId` and `containerId` |
| `dueDate` | LocalDate | yes | May be in the future |
| `title` | String | yes | |
| `personId` | UUID | no | The person in charge; empty for anyone (WA-03) |
| `notes` | String | no | |
| `doneAt` | Instant | no | Set when the user marks it as done |
| `rearingSeriesId` | UUID | no | Soft reference: the rearing series the task is a step of (RS-06, ADR 0112); kept when the task is changed |
| `rearingStep` | RearingStep | no | The step of the series the task was made for (RS-05); only with `rearingSeriesId` |

### CalendarEvent
A date of the operation that is no task, e.g. a meeting or a migration (CA-01, [calendar](../02-features/calendar.md)). Inspection due dates, withdrawal ends, out-winterings and tasks are shown beside it but not stored as events (CA-10).

| Field | Type | Required | Notes |
|---|---|---|---|
| `title` | String | yes | Up to 60 characters |
| `startDate` | LocalDate | yes | May be in the past or the future |
| `endDate` | LocalDate | no | Not before `startDate`, at most 366 days after it; empty for a single day |
| `startTime` | LocalTime | no | Hours and minutes, only shown |
| `apiaryId` | UUID | no | The apiary the event is about |
| `colonyId` | UUID | no | The colony the event is about; an event names at most one of `colonyId` and `apiaryId` |
| `notes` | String | no | |

### OwnHiveType
A hive type defined by the operation, in addition to the predefined ones (HT-04, [ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md)).

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–20 characters after trimming (QR-41). Unique among live own types, ignoring case; duplicates can arise from sync and are shown side by side. |
| `colour` | LabelColour | yes | The label colour (HT-10, QR-37, [ADR 0047](../07-decisions/0047-label-colour-by-hive-type.md)): `BLUE`, `GREEN`, `RED`, `PURPLE`, `ORANGE`, `PINK`, `TEAL`, `BROWN`, `OLIVE`, `GREY`. |

- An own type that a live hive refers to cannot be deleted on the device (HT-06).

- Two more fields, `removalAllowed` (Boolean, default true) and `combWeightGrams` (Int > 0, no weight when empty), tell whether honey is removed from the type and how much a full honey comb weighs (HV-18, HV-20, [ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md)).
- `prefix` (String, 1–10 characters, no `|`) numbers the labels of the type printed in advance (HT-14); `labelWidthMm` and `labelHeightMm` (Int, 40–200, both or none) are its label size (HT-13, [ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)).

### HiveTypeSetting
The changes the beekeeper made to a predefined hive type (HT-11). One record per type code, made on the first edit; its `id` is a name-based UUID of the code, so phones that edit the same type write the same record.

| Field | Type | Required | Notes |
|---|---|---|---|
| `code` | HiveType | yes | `DADANT`, `ZANDER`, … (HT-02) |
| `name` | String | no | 1–20 characters (QR-41); empty shows the name of the app's language |
| `colour` | LabelColour | no | Empty keeps the fixed colour of the type (QR-37) |
| `removalAllowed` | Boolean | no | Empty: true, except for `NUCLEUS_BOX` and `MATING_NUC` (HT-12) |
| `combWeightGrams` | Int > 0 | no | A full honey comb of this type (HV-20) |
| `prefix` | String | no | 1–10 characters, no `\|`; empty keeps the default of the type (HT-14) |
| `labelWidthMm`, `labelHeightMm` | Int | no | 40–200 each, both or none; none uses the label page of the settings (HT-13) |

### HarvestContainer
A container for honey (HV-26, [ADR 0057](../07-decisions/0057-extractions-and-containers.md)).

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–20 characters after trimming; unique among live containers, ignoring case |
| `typeId` | UUID → ContainerType | no | Soft reference (HV-29) |

- A container holds the batch that names it and has no `emptiedOn`; without such a batch it is free. Nothing else is stored about its state.

### ContainerType
A kind of container, such as a bucket or a barrel (HV-28, [ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)).

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–20 characters after trimming; unique among live container types, ignoring case |
| `prefix` | String | yes | 1–10 characters, no `\|`; offered from the name (HV-28) |
| `labelWidthMm`, `labelHeightMm` | Int | no | 40–200 each, both or none; none uses the label page of the settings (HT-13) |

- A container type that a live container refers to cannot be deleted on the device (HV-28).

### HarvestExtraction
One run of extracting combs (HV-22), a part of a batch.

| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `personId` | UUID | no | Who extracted (WA-02, HV-25); a new extraction gets this device's person |
| `amountGrams` | Int > 0 | yes | Entered by the beekeeper, preset with the estimate (HV-22) |
| `waterMilli` | Int 5000–40000 | no | Water content read from the refractometer, in % × 1000 (HQ-17) |

### HarvestAnalysis
A lab analysis of a batch ([honey quality](../02-features/honey-quality.md), [ADR 0074](../07-decisions/0074-honey-quality-data-in-the-free-harvest.md), HQ-03).

| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `lab` | String | no | |
| `waterMilli` | Int ≥ 0 | no | Water in % × 1000 |
| `hmfMilli` | Int ≥ 0 | no | HMF in mg/kg × 1000 |
| `diastaseMilli` | Int ≥ 0 | no | Diastase number (Schade) × 1000 |
| `sugarSumMilli` | Int ≥ 0 | no | Fructose and glucose in g/100 g × 1000 |
| `sucroseMilli` | Int ≥ 0 | no | Sucrose in g/100 g × 1000 |
| `insolubleMilli` | Int ≥ 0 | no | Water-insoluble matter in g/100 g × 1000 |
| `freeAcidsMilli` | Int ≥ 0 | no | Free acids in meq/kg × 1000 |
| `conductivityMilli` | Int ≥ 0 | no | Conductivity in mS/cm × 1000 |
| `notes` | String | no | |

- At least one value is set. The verdicts against the limits are calculated from the class and the mark of the batch, never stored (HQ-04).

### HarvestFilling
Honey of a batch filled into jars (HQ-07).

| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `jars` | Int ≥ 1 | yes | |
| `labelFrom`, `labelTo` | Int ≥ 1 | no | The label numbers of the EOS, both or none, from not above to |
| `jarGrams` | Int > 0 | no | |
| `jarItemId`, `lidItemId`, `labelItemId` | UUID | no | The [stock items](#stockitem) the filling used (ST-06); each loses `jars` pieces |
| `notes` | String | no | |

### HarvestCleaning
A cleaning or check of the extraction room and its equipment (HQ-13); the fields follow the HACCP-Betriebsheft of the Qualitätszeichen.

| Field | Type | Required | Notes |
|---|---|---|---|
| `date` | LocalDate | yes | Not in the future |
| `cleaned` | Set of CleaningItem | no | `ROOM`, `EQUIPMENT`, `FLOOR_PLATES`, `JARS`, `LIQUEFIER`, `OTHER`; stored as a sorted, comma-separated text |
| `checked` | Set of CleaningCheck | no | `TOWELS_SOAP`, `WASTE_BIN`, `RUST`, `LIDS`; stored the same way |
| `agent` | String | when `cleaned` is not empty | 1–60 characters after trimming |
| `personId` | UUID | no | Who cleaned (WA-02); a new cleaning gets this device's person |
| `notes` | String | no | |

- At least one of `cleaned` and `checked` is not empty. A cleaning belongs to no batch. The hint of HQ-16 is calculated from the dates.

### HarvestLiquefaction
Honey of a batch that was warmed to make it liquid again (HQ-09).

| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `honeyCelsius` | Int 20–100 | yes | The temperature measured in the honey (HQ-09) |
| `device` | String | no | Type of the melting device |
| `deviceCelsius` | Int 20–100 | no | The temperature of the device |
| `notes` | String | no | |

### HarvestRemoval
Honey taken from a colony, before the extraction ([ADR 0055](../07-decisions/0055-honey-removal-at-the-colony-batch-after-the-extraction.md), HV-12).

| Field | Type | Required | Notes |
|---|---|---|---|
| `colonyId` | UUID | yes | Soft reference |
| `date` | LocalDate | yes | Not in the future |
| `combs` | Int 1–99 | no | Full combs of the honey chamber (HV-16); empty when the amount was entered in kg |
| `amountGrams` | Int > 0 | no | The amount entered in kg (HV-13), or `combs` times the weight of the type when saved (HV-17); empty without both |
| `amountEntered` | Boolean | yes | True when `amountGrams` was entered, false when it is an estimate. At least one of `combs` and an entered amount is given. |
| `personId` | UUID | no | Who took the honey (WA-02, HV-25); a new removal gets this device's person |
| `honeyType` | String | no | HV-23 |
| `extractionId` | UUID | no | Soft reference; empty while the removal is in no extraction (HV-21). A deleted extraction leaves the removal open (HV-24). |

### Template
A prepared treatment, task or inspection (TP-01, [templates and quick actions](../02-features/templates-and-quick-actions.md)). Records created from it do not refer to it (TP-05).

| Field | Type | Required | Notes |
|---|---|---|---|
| `kind` | TemplateKind | yes | `TREATMENT`, `TASK`, `INSPECTION`, `FEEDING` (FD-12). Does not change after creation. |
| `name` | String | yes | 1–40 characters after trimming. Unique among live templates, ignoring case. |
| `position` | Int ≥ 0 | yes | Order in the template list and of the quick actions. Equal positions are sorted by name. |
| `quickAction` | Boolean | yes | Shown as a button on the colony detail (TP-10) |
| `product` | String | treatment | As on the package |
| `dose` | String | no | Treatment only |
| `lengthDays` | Int 1–60 | no | Treatment only; empty means one day. The end date is the start date plus `lengthDays` − 1. |
| `withdrawalDays` | Int ≥ 0 | no | Treatment only. Entered by the beekeeper from the product label; the app never suggests a value ([ADR 0043](../07-decisions/0043-withdrawal-days-in-templates.md)). |
| `title` | String | task | |
| `dueInDays` | Int 0–365 | task | Days from the day the task is created to its due date |
| `personId` | UUID | no | Task only: the person in charge |
| `strength`, `broodFrames`, `eggsSeen`, `openBroodSeen`, `cappedBroodSeen`, `queenSeen`, `queenCells`, `queenlessSuspected`, `foodStores`, `gentleness`, `calmness`, `swarmTendency` | as in [Inspection](#inspection) | no | Inspection only; at least one of them set |
| `feed`, `unit`, `product`, `amountMilli` | as in [Feeding](#feeding) | feeding: `feed` | Feeding only (FD-12); `product` is shared with the treatment column |
| `notes` | String | no | Copied into the record's notes |

- Fields of another kind are empty. "treatment", "task" or "feeding" in the Required column means required for that kind.

### Person
Someone who works in the operation (WA-01). Not an account: anyone with the sync folder can pick any person.

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–60 characters after trimming |
| `active` | Boolean | yes | An inactive person is no longer offered but stays on the records |

### Vehicle
A vehicle of the operation (VL-01). Lives in the beekeeping file ([ADR 0070](../07-decisions/0070-person-folders-and-vehicles-in-the-beekeeping-file.md)).

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–60 characters after trimming |
| `plate` | String | no | Licence plate |
| `active` | Boolean | yes | An inactive vehicle is no longer offered but stays on the trips |

### TimeEntry
Working time of a person (TT-01). Lives in the person's file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `personId` | UUID | yes | The person who worked |
| `date` | LocalDate | yes | Not in the future |
| `durationMinutes` | Int | yes | 1–1440 |
| `activity` | Enum | yes | `INSPECTION`, `TREATMENT`, `HARVEST`, `HONEY_PROCESSING`, `FEEDING`, `APIARY_WORK`, `WORKSHOP`, `ADMINISTRATION`, `OTHER` |
| `apiaryId` | UUID | no | Not together with `colonyId` |
| `colonyId` | UUID | no | Not together with `apiaryId` |
| `notes` | String | no | |
| `createdBy` | UUID | no | Device ID of the device that made the entry; never changes (TT-06, [ADR 0092](../07-decisions/0092-the-creating-device-may-change-an-entry-for-another-person.md)). Missing on entries made before |

### Trip
A trip with a vehicle (VL-02). Lives in the person's file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `personId` | UUID | yes | The driver |
| `vehicleId` | UUID | yes | |
| `date` | LocalDate | yes | Not in the future |
| `distanceKm` | Int | yes | ≥ 1; the difference of the readings when both are given (VL-03) |
| `startKm`, `endKm` | Int | no | Odometer readings, both or none; `endKm` ≥ `startKm` |
| `fromApiaryId`, `toApiaryId` | UUID | no | Start and destination as an apiary |
| `fromHome`, `toHome` | Boolean | yes | Start and destination are home (VL-10, [ADR 0122](../07-decisions/0122-home-as-a-field-of-the-trip.md)); then no apiary and no text |
| `fromText`, `toText` | String | no | Start and destination as free text, when neither an apiary nor home is chosen |
| `purpose` | String | no | |
| `createdBy` | UUID | no | As on the time entry (VL-07) |

### StockItem
Material of the operation (ST-01). Lives in the beekeeping file ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)).

| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–60 characters after trimming; unique among live items, ignoring case |
| `kind` | StockKind | yes | `JARS`, `LIDS`, `LABELS`, `FRAMES`, `FEED`, `TREATMENT`, `OTHER` |
| `unit` | StockUnit | yes | `PIECE`, `KG`, `LITRE`; kind and unit do not change after the first booking |
| `minimumMilli` | Int ≥ 0 | no | Minimum stock in thousandths of the unit |
| `place` | String | no | Where it lies, up to 60 characters |
| `active` | Boolean | yes | |
| `notes` | String | no | |

### StockBooking
A change of an item's stock (ST-05). Lives in the beekeeping file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `itemId` | UUID | yes | Hard reference: the parent |
| `date` | LocalDate | yes | Not in the future |
| `quantityMilli` | Int ≠ 0 | yes | Thousandths of the unit; positive in, negative out. Whole pieces for `PIECE`. |
| `reason` | StockReason | yes | `PURCHASE`, `USE`, `CORRECTION`, `OTHER` |
| `notes` | String | no | |

### Booking
An income or expense (MO-01). Lives in the business file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `type` | BookingType | yes | `INCOME`, `EXPENSE` |
| `date` | LocalDate | yes | Not in the future |
| `category` | BookingCategory | yes | Income: `HONEY_SALES`, `COLONIES_QUEENS`, `WAX`, `SUBSIDIES`, `OTHER_INCOME`; expenses: `MATERIAL`, `FEED`, `TREATMENT`, `VEHICLE`, `FEES`, `OTHER_EXPENSE`; matches `type` |
| `subcategoryId` | UUID | no | A [subcategory](#bookingsubcategory) of the same category |
| `amountCents` | Int 1–99,999,999 | yes | Gross, in euro cents |
| `vatPermille` | Int 0–1000 | no | The VAT rate in tenths of a percent (MO-04) |
| `description` | String | no | Up to 60 characters |
| `stockBookingId` | UUID | no | The stock booking a material, feed or treatment expense created (MO-08) |
| `notes` | String | no | |

### BookingSubcategory
| Field | Type | Required | Notes |
|---|---|---|---|
| `category` | BookingCategory | yes | Does not change |
| `name` | String | yes | 1–40 characters; unique within the category, ignoring case |

### Product
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–60 characters; unique among live products, ignoring case |
| `honeyType` | String | no | |
| `jarGrams` | Int > 0 | no | Empty for a loose product sold by the kilogram |
| `consumerPriceCents` | Int ≥ 0 | yes | Per jar, or per kilogram for a loose product |
| `retailerPriceCents` | Int ≥ 0 | no | Empty: the consumer price applies to everyone |
| `active` | Boolean | yes | |

### Customer
| Field | Type | Required | Notes |
|---|---|---|---|
| `name` | String | yes | 1–60 characters |
| `retailer` | Boolean | yes | |
| `phone` | String | no | Rules of `Contact.phone` |
| `address` | String | no | Up to 200 characters |
| `notes` | String | no | |
| `active` | Boolean | yes | |

### Sale
| Field | Type | Required | Notes |
|---|---|---|---|
| `date` | LocalDate | yes | Not in the future |
| `customerId` | UUID | no | Empty for a sale without customer (SA-03) |
| `notes` | String | no | |

### SaleLine
| Field | Type | Required | Notes |
|---|---|---|---|
| `saleId` | UUID | yes | Hard reference: the parent |
| `productId` | UUID | yes | Soft reference |
| `batchId` | UUID | yes | Soft reference to the harvest batch |
| `jarGrams` | Int > 0 | no | Copied from the product when saved; empty for loose honey |
| `jars` | Int ≥ 1 | with `jarGrams` | |
| `grams` | Int ≥ 1 | without `jarGrams` | Loose honey |
| `unitPriceCents` | Int ≥ 0 | yes | Per jar or per kilogram |
| `vatPermille` | Int 0–1000 | no | |

### HoneyCorrection
A change of the honey stock that is no sale (SA-10). Lives in the business file.

| Field | Type | Required | Notes |
|---|---|---|---|
| `batchId` | UUID | yes | Soft reference |
| `date` | LocalDate | yes | Not in the future |
| `jarGrams`, `jars` | Int | no | Jars of a size, both or none; `jars` may be negative for an inventory that found more |
| `grams` | Int ≠ 0 | no | Loose honey; exactly one of `jars` and `grams` is set |
| `reason` | HoneyCorrectionReason | yes | `BREAKAGE`, `OWN_USE`, `GIFT`, `LOSS`, `INVENTORY` |
| `notes` | String | no | |

## Calculated Values
These values are never stored, so they cannot conflict during sync. Each calculation gets JVM unit tests.

| Value | Rule |
|---|---|
| Growing degree sum of a station and year | Sum of the weighted daily means from 1 January up to yesterday (GD-01 to GD-05) |
| Current hive of a colony | The hive of its open placement |
| Current colony of a hive / hive empty | The colony of its open placement; empty if there is none |
| Current apiary of a hive | The apiary of its open stay; empty if there is none (WA-11) |
| Apiary of a hive on a date | The apiary of the stay with `from` ≤ date ≤ `to` (or `to` empty); on a move day the later stay applies |
| Apiary of a record | The apiary where the hive of the record's colony stood on the record's date: inspections, treatments (start date) and harvest entries (batch date) (WA-14) |
| "Back to" of a migration | The apiary all chosen hives came from, when each began its open stay on the same day and its stay before ended that day at that apiary (WA-15) |
| Hive of a colony on a date | The hive of the placement with `from` ≤ date ≤ `to` (or `to` empty). On a move day the placement with the later `from` applies. Empty if there is none. |
| Season default for a date | The interval of the season period whose start day is the latest on or before the date, counted back over the year end; in a winter rest the interval of the first period with days after it (RM-03, RM-41) |
| Next inspection due | The base date + `inspectionIntervalDays` of the colony, or the season default for today's date if empty. The base date is the later of the latest inspection and `inspectionSkippedOn` (RM-42); without both, the date of the colony's first placement. |
| End of withdrawal period | (`endDate`, or `date` if empty) + `withdrawalDays`. The app reminds the user on this date. |
| Batch total | Sum of `amountGrams` of the batch's entries |
| Stock of an item | Sum of `quantityMilli` of its bookings minus 1000 × `jars` of every filling that names it as jar, lid or label item (ST-04) |
| Honey stock of a batch | Loose grams: batch total − Σ fillings `jars` × `jarGrams` − Σ loose sale lines `grams` − Σ corrections `grams`. Jars of a size: Σ fillings `jars` of that `jarGrams` − Σ sale lines and corrections `jars` of that `jarGrams`. Fillings without `jarGrams` count as jars of unknown size (SA-08) |
| Sale total | Σ per line: `jars` × `unitPriceCents`, or `grams` × `unitPriceCents` / 1000 rounded to the cent (SA-03) |
| Net and VAT of an amount | Net = gross × 1000 / (1000 + `vatPermille`), rounded to the cent; VAT = gross − net (MO-04) |
| Queen marking colour | From the queen's `year`: years ending in 1/6 white, 2/7 yellow, 3/8 red, 4/9 green, 5/0 blue |

## References
Every reference between records is either hard or soft. This decides what happens when the referenced record is deleted ([ADR 0010](../07-decisions/0010-deleted-references-and-cascade-restore.md)).

| Reference | Kind | When the referenced record is deleted |
|---|---|---|
| `ColonyPlacement.colonyId` | hard | Deleted with it (cascade) |
| `Inspection.colonyId` | hard | Deleted with it (cascade) |
| `Treatment.colonyId` | hard | Deleted with it (cascade) |
| `Feeding.colonyId` | hard | Deleted with it (cascade) (FD-07) |
| `Feeding.hiveId`, `Feeding.personId` | soft | Kept; the feeding shows a deleted hive or an inactive person like an inspection |
| `Task.colonyId` | hard | Deleted with it (cascade) |
| `CalendarEvent.colonyId` | hard | Deleted with it (cascade) (CA-03) |
| `HiveStay.hiveId` | hard | Deleted with it (cascade) |
| `HarvestEntry.batchId` | hard | Deleted with it (cascade) |
| `ColonyPlacement.hiveId` | soft | Kept; shown as "deleted hive" |
| `Inspection.hiveId` | soft | Kept; shown as "deleted hive" |
| `HarvestRemoval.colonyId` | soft | Kept; shown as "deleted colony" and counted in estimates (HV-24) |
| `HarvestRemoval.extractionId` | soft | Kept; a deleted extraction leaves the removal open (HV-24) |
| `HarvestExtraction.batchId` | hard | Deleted with it (cascade) |
| `HarvestCleaning.personId` | soft | People are not deleted, only marked inactive |
| `HarvestAnalysis.batchId`, `HarvestFilling.batchId`, `HarvestLiquefaction.batchId` | hard | Deleted with it (cascade, HQ-12) |
| `Attachment.analysisId` | hard | Deleted with it (cascade, HQ-06) |
| `HarvestBatch.containerId` | soft | Kept; shown as "deleted container" (HV-26) |
| `HarvestEntry.colonyId` | soft | Kept; shown as "deleted colony" and counted in totals |
| `HiveStay.apiaryId` | soft | The open stays end on the day of the deletion (HM-03); the history shows "deleted apiary" |
| `Attachment.inspectionId` | hard | Deleted with it (cascade, AT-09) |
| `Attachment.purchaseId` | hard | Deleted with it (cascade, TR-07) |
| `Treatment.purchaseId` | soft | Kept; the treatment shows no purchase (TR-07) |
| `TimeEntry.apiaryId`, `TimeEntry.colonyId`, `Trip.fromApiaryId`, `Trip.toApiaryId`, `Trip.vehicleId` | soft | Kept; shown as "Unknown apiary", "Unknown colony" or "Unknown vehicle" (BU-07) |
| `TimeEntry.personId`, `Trip.personId` | soft | People are not deleted, only marked inactive |
| `Task.apiaryId` | soft | Kept; the task shows no apiary |
| `CalendarEvent.apiaryId` | soft | Kept; the event shows no apiary (CA-03) |
| `Apiary.contactId` | soft | Kept; the apiary shows no contact (AC-10) |
| `Task.containerId` | soft | Kept; shown as "deleted container" (HV-30) |
| `Task.personId`, `Inspection.personId`, `Treatment.personId`, `Template.personId`, `HarvestRemoval.personId`, `HarvestExtraction.personId` | soft | People are not deleted, only marked inactive (WA-01) |
| `Hive.ownTypeId` | soft | Kept; the hive shows "deleted type" (HT-06) |
| `HarvestContainer.typeId` | soft | Kept; the container shows "deleted type" (HV-28) |
| `StockBooking.itemId` | hard | Deleted with it (cascade, ST-12) |
| `HarvestFilling.jarItemId`, `lidItemId`, `labelItemId` | soft | Kept; shown as "deleted item" (ST-12) |
| `Booking.subcategoryId` | soft | Kept; the booking shows no subcategory (MO-03) |
| `Booking.stockBookingId` | soft | Deleting the expense deletes the stock booking by the app, not by cascade (MO-08) |
| `Attachment.bookingId` | hard | Deleted with it (cascade, MO-05) |
| `Attachment.koerungId` | hard | Deleted with it (cascade, KO-05) |
| `RearingCell.seriesId` | hard | Deleted with it (cascade, RS-08) |
| `RearingSeries` references (including `matingStationId`), `RearingCell.hiveId`, `RearingCell.queenId`, `Task.rearingSeriesId`, `Queen.rearingSeriesId`, `ColonyFormation.rearingSeriesId` | soft | Kept; shown as deleted or not shown |
| `ColonyFormation.colonyId` | hard | Deleted with it (cascade, CF-11) |
| `ColonyFormation.motherColonyId`, `ColonyFormation.queenId` | soft | Kept; shown as "deleted colony" or "deleted queen" (CF-11) |
| `SaleLine.saleId` | hard | Deleted with it (cascade, SA-13) |
| `Sale.customerId`, `SaleLine.productId`, `SaleLine.batchId`, `HoneyCorrection.batchId` | soft | Kept; shown as "deleted customer", "deleted product" or "deleted batch" (SA-13) |

The parent of a record is the target of its hard reference.

## Deleting
- Deleting means setting `deletedAt` and increasing `version`. The record stays as a tombstone.
- A cascade gives the parent and all records deleted with it the same `deletedAt`. This is how a cascade is recognised later (see [sync format](../04-architecture/sync-format.md#cascade-restore)).
- Deleting a colony also deletes its placements, inspections, combs and boxes, treatments and tasks, each as its own tombstone. Harvest entries keep their `colonyId` and show "deleted colony", so harvest totals stay correct.
- Deleting a harvest batch also deletes its entries and extractions; the removals of the extractions are open again.
- Deleting an apiary ends the open stays of its hives on that day. The hives and their history are kept (HM-03).
- Deleting a hive also deletes its stays.
- A hive can only be deleted when it has no open placement. Its closed placements and the inspections that reference it are kept and show "deleted hive".
- A live record whose parent is deleted can only arise through sync. It stays hidden and is listed in the sync notice; it does not bring the parent back.
- If a deletion of a parent is cancelled by a later change during sync, the records deleted in the same cascade come back with it (see [sync format](../04-architecture/sync-format.md#cascade-restore)).

## Device-Local Data (not synced)
These live on each device, never in the sync file. They are kept in two stores:

- **Settings** (`settings`): the beekeeper's choices. Android's backup and the transfer to a new phone carry them, together with the database.
- **Device state** (`device`): what identifies this device to the sync. It is excluded from Android's backup and from the transfer to a new phone (SY-21, [ADR 0026](../07-decisions/0026-android-backup-without-device-state.md)). The attachment files (`files/attachments`) are excluded too (SY-29, [ADR 0091](../07-decisions/0091-attachments-not-in-the-android-backup.md)).

| Setting | Store | Notes |
|---|---|---|
| Device ID | Device state | Random UUID created on first use |
| Season default intervals | Settings | Periods, each with a start day (day and month) and an interval of 1–60 days or a winter rest (RM-41). A period applies until the day before the next start day; the last one runs over the year end. 1 to 12 periods with different start days, never 29 February. At least one period has days. Default: from 1 March 14 days, from 1 April 7 days, from 1 August 14 days, from 1 November winter rest. Editable ([ADR 0016](../07-decisions/0016-season-periods-by-start-date.md), [ADR 0085](../07-decisions/0085-winter-rest-as-a-season-without-inspections.md)). Stored as text, e.g. `03-01:14,04-01:7,08-01:14,11-01:rest`; an unreadable value falls back to the default. |
| Reminder time of day | Settings | When due notifications are shown. Default 08:00 (RM-31). |
| Label page layout | Settings | Label width and height, page margin and gap between labels, in whole mm. Columns and rows are not stored: as many labels as fit on A4 (210 × 297 mm). Default: labels 60 × 65 mm, margin 10 mm, gap 0 mm, which gives 3 × 4 labels edge to edge (QR-11, QR-17). Label sides 40–200 mm (QR-40), margin and gap 0–50 mm; at least one label must fit (QR-14). |
| Label lines | Settings | Whether labels show the line with the app icon (default on, QR-29) and the hive type (default off, QR-30). |
| Label codes | Settings | Whether new labels can be read with any camera (default) or with HiveDirector only (QR-49). |
| This device's person | Device state | The person new inspections, treatments and tasks get, and whose tasks "Only mine" shows (WA-02, WA-04). Not in the backup, since a restored phone may belong to someone else. |
| Chosen weather stations | Settings | Up to 5 stations of the Open Data Hub, each with its code and name (GD-08). The downloaded daily means and the list of stations are a file in the app's no-backup folder, rebuilt from the internet (GD-09, GD-15, GD-16, [ADR 0101](../07-decisions/0101-daily-means-on-the-device-and-a-cache-of-three-years.md)). |
| Map note | Settings | The tile server for which the first-open note of the map was shown; empty until shown (AM-11). The map tile cache is MapLibre's database file, left out of Android's backup (AM-09). |
| Only mine | Settings | The "Only mine" filter of the due overview and the notification. Default off (WA-04). |
| Theme mode | Settings | Like the system, light or dark. Default like the system (LF-09). |
| Wallpaper colours | Settings | Use Android's dynamic colours instead of the honey colours. Default off (LF-01). |
| Person folders | Device state | Persisted SAF folder URI per connected person (BU-04). Empty until connected. |
| Running timer | Device state | Start instant, activity and apiary of the timer of the time tracking; empty when none runs (TT-03). |
| Sync folder | Device state | Persisted SAF folder URI. Empty until chosen. |
| Last synced file | Device state | Fingerprint of the sync file after the last successful sync and this device's `lastSyncAt` in it, so a run without changes can stop early ([ADR 0039](../07-decisions/0039-skip-unchanged-sync.md)). |
| Last successful sync | Device state | For the status display only. The 180-day notice uses this device's `lastSyncAt` in the sync file. |
| Sync notices | Device state | The notices of the last sync and whether they were seen (SY-20). |
| Error log | Own file | Errors and the trail of the last actions (ER-01–ER-08). A file in the app's no-backup folder, so Android's backup leaves it out; at most 200 errors of the last 30 days and 50 actions. An unreadable file is replaced with an empty log. |
| Synced version per record | Database | `syncedVersion`: the record's `version` after the last successful sync. A column of each record in the local database, not a setting. Used to detect concurrent edits (see [sync format](../04-architecture/sync-format.md#merge)). |

If a store's file is damaged and cannot be read, it is replaced with an empty one. Every setting in it then falls back to its default; for the device state this means a new device ID (harmless, as after a reinstall, see [sync format](../04-architecture/sync-format.md#device-id)) and a sync folder to be chosen again. Records in the database are not affected.

Apps updated from a version before 0.8.0 kept everything in the settings store. The update moves the sync folder, the last sync and the notices into the device state. The old device ID is not moved: a settings file restored from an old backup may carry the ID of another phone, so the device takes a new ID once.

## History of the Model
| Version | Change |
|---|---|
| 0.11 (M12) | `Colony.name` optional; database version 2 (LO-08, [ADR 0034](../07-decisions/0034-colony-known-by-its-hive.md)) |
| 0.12 (M13) | `Person`, `HiveStay`; `Reminder` becomes `Task` with `apiaryId` and `personId`; `personId` on inspections and treatments; `Hive.apiaryId` replaced by stays. Database versions 3 and 4 convert the data, including each hive's apiary into an open stay; sync format 3 ([sync format](../04-architecture/sync-format.md)). In the app, `Hive.apiaryId` remains as the current apiary, read from the open stay. |
| 0.15 (M16) | `Hive.type`, `Hive.ownTypeId`, `OwnHiveType` with `colour` ([ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md)); database version 5 adds them empty; sync format 4 |
| 0.16 (M17) | `Template` ([templates and quick actions](../02-features/templates-and-quick-actions.md)); database version 6 adds the table empty; sync format 5 |
| 0.18 (M19) | `HarvestRemoval`, `HarvestExtraction`, `HarvestContainer`, `HiveTypeSetting`, `HarvestBatch.containerId` and `emptiedOn`, `OwnHiveType.removalAllowed` and `combWeightGrams` ([ADR 0055](../07-decisions/0055-honey-removal-at-the-colony-batch-after-the-extraction.md), [ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md)); database version 7 adds the tables empty and the two columns with their defaults; sync format 6 |
| M20 | `ContainerType`; `HarvestContainer.typeId`; `prefix`, `labelWidthMm` and `labelHeightMm` on `OwnHiveType` and `HiveTypeSetting` ([ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)); database version 8 adds the table and the columns, own types get a prefix from their name; sync format 7 |
| M22 | `Task.containerId` ([ADR 0064](../07-decisions/0064-tasks-of-apiaries-and-containers.md)); database version 9 adds the column empty; sync format 8 |
| M24 | `Attachment`, `MedicinePurchase`, `Treatment.purchaseId` ([attachments and register](../02-features/attachments-and-register.md), [ADR 0069](../07-decisions/0069-attachments-as-files-next-to-the-sync-file.md)); database version 10 adds the tables and the column empty; sync format 9 |
| M25 | `Vehicle` (beekeeping file), `TimeEntry` and `Trip` (person files) ([business area](../02-features/business-area.md), [ADR 0070](../07-decisions/0070-person-folders-and-vehicles-in-the-beekeeping-file.md)); database version 11 adds the three tables empty; sync format 10 |
| M26 | `HarvestAnalysis`, `HarvestFilling`, `HarvestLiquefaction`, `HarvestCleaning`, `Attachment.analysisId` and kind `LAB_REPORT`, `HarvestBatch.qualityClass` and `qualityMark`, `HarvestExtraction.waterMilli` ([honey quality](../02-features/honey-quality.md), [ADR 0074](../07-decisions/0074-honey-quality-data-in-the-free-harvest.md)); database version 12 adds the tables and the columns empty; sync format 11 |
| M29 | `Contact`, `Apiary.contactId` ([apiary contacts](../02-features/apiary-contacts.md)); database version 13 adds the table and the column empty; sync format 12 |
| M27 | `StockItem`, `StockBooking`, the item references of `HarvestFilling` (beekeeping file); `Booking`, `BookingSubcategory`, `Product`, `Customer`, `Sale`, `SaleLine`, `HoneyCorrection`, `Attachment.bookingId` (business file) ([ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md), [ADR 0077](../07-decisions/0077-honey-and-material-stock-calculated-from-records.md)); database version 14 adds the tables and columns empty; sync format 13 |
| M28 | `Queen`, `QueenAssignment`; `Colony.queenYear`, `queenMarked` and `queenNotes` removed ([ADR 0072](../07-decisions/0072-queen-as-a-record-of-its-own.md)); database version 15 converts the colony fields into queens with assignments; sync format 14 |
| M28 (#169) | `NeedleTest`, `SugarTest`; `Colony.breedingExclusion`; database version 16 adds the tables and the column empty; sync format 15 |
| M28 (#168) | `Inspection.gentleness`, `calmness`, `swarmTendency` and the same three fields of the inspection templates; database version 17 adds the columns empty; sync format 16 |
| M28 (#168, BT-06) | `BreedingAssessment`; database version 18 adds the table empty; sync format 17 |
| M28 (#170, KO-01) | `KoerungResult`; database version 19 adds the table empty; sync format 18 |
| M28 (#170, KO-05) | `Attachment.koerungId` and kind `KOERUNG_PAPER`; database version 20 adds the column empty; sync format 19 |
| M30 | `ColonyFormation` ([colony formation](../02-features/colony-formation.md)); database version 21 adds the table empty; sync format 20 |
| 0.30.2 (IN-14) | `Inspection.combsChange`, `foundationChange`, `broodCombsChange`, `foodCombsChange` and the same four fields of the inspection templates; database version 22 adds the columns empty; sync format 21 |
| CB-08 | `CombChange` ([combs and boxes](../02-features/combs-and-boxes.md)) replaces the four comb fields of the inspection and of its templates; database version 23 adds the table, turns the combs of live inspections into records and rebuilds the inspection and template tables without the comb columns; sync format 22 |
| TT-06, VL-07 | `TimeEntry.createdBy`, `Trip.createdBy`; database version 25 adds the columns empty; sync format 25 |
| M35 | `Feeding`; `Template.feed`, `unit` and `amountMilli` and the kind `FEEDING` ([feeding](../02-features/feeding.md), [ADR 0097](../07-decisions/0097-feeding-as-a-record-with-a-fixed-feed-list.md)); database version 26 adds the table and the columns empty; sync format 26 |
| M37 | `CalendarEvent` ([calendar](../02-features/calendar.md), [ADR 0098](../07-decisions/0098-calendar-shows-events-and-due-items-beside-the-tasks.md)); database version 27 adds the table empty; sync format 27 |
| M43 | `MatingStation`, `RearingSeries`, `RearingCell`; `Task.rearingSeriesId` and `rearingStep`, `Queen.rearingSeriesId`, `ColonyFormation.rearingSeriesId` ([queen rearing](../02-features/queen-rearing.md), [ADR 0112](../07-decisions/0112-rearing-series-with-ordinary-tasks.md), [ADR 0113](../07-decisions/0113-mating-stations-entered-by-hand.md)); database version 28 adds the tables and the columns empty; sync format 28 |

## Open Questions
Open points about the data model are collected in [open questions](../08-delivery/open-questions.md).
