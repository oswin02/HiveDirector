# HiveDirector – Sync Format

As of: 2026-12-17. Status: binding; format 29 is in place.

This document describes the JSON file that devices share through the user's cloud storage, and how a sync run works. It describes format 2, which replaced format 1 (up to 0.10) in M12, and format 3, which adds the record kinds of M13 (see [format 3](#format-3)). Formats 4 to 8 add the hive types of M16, the templates of M17, the honey removal of M19, the label sizes and container types of M20 and the tasks of containers of M22 (see [format 4](#format-4) to [format 8](#format-8)). Formats 9 and 10 add the attachments and medicine purchases of M24 and, in M25, the vehicles and a file of its own for the hours and trips of each person (see [format 9](#format-9) and [format 10](#format-10)). Format 11 adds the honey quality of M26 (see [format 11](#format-11)), format 12 the contacts of the apiaries of M29 (see [format 12](#format-12)), format 13 the stock and the business file of M27 (see [format 13](#format-13)), format 14 the queens of M28 (see [format 14](#format-14)), format 15 the Varroa tests of M28 (see [format 15](#format-15)), format 16 the breeding traits of the inspection (see [format 16](#format-16)), format 17 the yearly breeding assessment (see [format 17](#format-17)), format 18 the Körung results of the queens (see [format 18](#format-18)), format 19 the reports of the Körung results (see [format 19](#format-19)), format 20 the colony formations of M30 (see [format 20](#format-20)), formats 21 and 22 the combs and boxes (see [format 21](#format-21) and [format 22](#format-22)), format 23 the skipped inspection (see [format 23](#format-23)), format 24 the year files and conflict copies of M34 (see [format 24](#format-24)), format 25 the creating device of time entries and trips (see [format 25](#format-25)), format 26 the feedings of M35 (see [format 26](#format-26)), format 27 the calendar events of M37 (see [format 27](#format-27)) format 28 the queen rearing of M43 (see [format 28](#format-28)) and format 29 home as start or destination of a trip (see [format 29](#format-29)). The records inside the file are described in the [data model](../03-domain/data-model.md). The binding rules are in the [requirements](../01-product/requirements.md).

## The File
- Name: `hivedirector-bees.json.gz`, in the folder the user selected through the system dialog (the beekeeping area, LO-03).
- Encoding: UTF-8, compact JSON without indentation, compressed with gzip ([ADR 0032](../07-decisions/0032-sync-format-2.md)). The example below is indented only for reading.
- Records in each array are sorted by `id`. Entries of `devices` are sorted by device ID. Object keys are written in a fixed order. The same data always produces the same file.
- Field names are camelCase and match the data model.
- Missing optional values are written as `null`, not left out.

### Value Formats
| Kind | JSON | Example |
|---|---|---|
| UUID | String, lower case | `"3f2a9c1e-…"` |
| Instant | String, ISO-8601, UTC, millisecond precision | `"2026-10-20T07:15:30.123Z"` |
| LocalDate | String, ISO-8601 | `"2026-10-20"` |
| Enum | String code | `"ACTIVE"` |
| Grams, scales, days | Integer | `12500` |

## Structure
The beekeeping file; person files and the business file hold fewer arrays (see [format 10](#format-10) and [format 13](#format-13)).

```json
{
  "format": "hivedirector-sync",
  "formatVersion": 27,
  "area": "bees",
  "writtenAt": "2026-10-20T07:15:30.123Z",
  "writtenBy": "0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f",
  "devices": {
    "0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f": { "lastSyncAt": "2026-10-20T07:15:30.123Z" }
  },
  "yearFiles": {},
  "apiaries": [],
  "hives": [],
  "colonies": [],
  "colonyPlacements": [],
  "hiveStays": [],
  "inspections": [],
  "treatments": [],
  "harvestBatches": [],
  "harvestEntries": [],
  "persons": [],
  "tasks": [],
  "calendarEvents": [],
  "ownHiveTypes": [],
  "templates": [],
  "hiveTypeSettings": [],
  "harvestRemovals": [],
  "harvestExtractions": [],
  "harvestContainers": [],
  "containerTypes": [],
  "attachments": [],
  "medicinePurchases": [],
  "vehicles": [],
  "harvestAnalyses": [],
  "harvestFillings": [],
  "harvestLiquefactions": [],
  "harvestCleanings": [],
  "contacts": [],
  "stockItems": [],
  "stockBookings": [],
  "queens": [],
  "queenAssignments": [],
  "needleTests": [],
  "sugarTests": [],
  "breedingAssessments": [],
  "koerungResults": [],
  "colonyFormations": [],
  "combChanges": [],
  "feedings": []
}
```

| Field | Meaning |
|---|---|
| `format` | Always `hivedirector-sync`. A file without it is not a HiveDirector file. |
| `formatVersion` | Integer, increased with every change to this format |
| `area` | `bees`, `person` or `business` (from format 10); a person file has `personId` after it |
| `writtenAt`, `writtenBy` | Last writer, for display and debugging only. Not used by the merge. |
| `devices` | Last successful sync per device. Used for the 180-day notice. |
| `yearFiles` | Beekeeping file only: the year files that exist, with a fingerprint each ([format 24](#format-24)) |

### A Live Record
```json
{
  "id": "3f2a9c1e-7b4d-4e2a-9f10-6c8d2b1a0e55",
  "version": 3,
  "updatedAt": "2026-10-19T16:02:11.000Z",
  "updatedBy": "0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f",
  "deletedAt": null,
  "number": "V-2026-014",
  "name": "Linden 3",
  "status": "ACTIVE",
  "notes": null
}
```

### A Tombstone
A deleted record keeps only its common fields. Its content is removed from the file.
```json
{
  "id": "9d0e…",
  "version": 4,
  "updatedAt": "2026-10-20T06:00:00.000Z",
  "updatedBy": "0b6e…",
  "deletedAt": "2026-10-20T06:00:00.000Z"
}
```

## Device ID
- A random UUID, created on the first launch and stored in the device state, apart from the settings ([data model](../03-domain/data-model.md#device-local-data-not-synced)).
- Not derived from hardware or account data.
- Never carried by Android's backup or the transfer to a new phone, so a restored app does not share its ID with the old phone (SY-21).
- Reinstalling or restoring the app creates a new device ID. That is fine: the old ID simply stops appearing.

## Merge
The merge is a pure function in `core/model`: `merge(local, remote, base) -> result + notices`. It has no Android dependencies and is covered by JVM unit tests.

`base` is, per record, the `version` this device had after its last successful sync (`syncedVersion`). It is stored locally next to each record and is never written to the sync file. A record created locally and never synced has no `syncedVersion`.

For each `id` that appears on both sides:

1. **Both live, or both deleted:** the higher `version` wins. With equal versions, the later `updatedAt` wins. With equal timestamps, the higher `updatedBy` (compared as a string) wins.
2. **One side deleted, the other live:** `updatedAt` decides, as the requirements ask for a time comparison here. If the change is later than the deletion, the live record wins and the deletion is cancelled. If the deletion is later, the record stays deleted. With equal timestamps, `updatedBy` decides. A cancelled deletion always gives a notice. A deletion that wins gives a notice only when the live side was changed since the last sync (`version` above `syncedVersion`, or never synced), because only then a change is lost (SY-09); otherwise it is an ordinary deletion reaching this device.
3. A record that exists on only one side is taken over as it is.

The winner is taken over as a whole record. Fields are never mixed from both sides.

**Concurrent edit notice:** if, in case 1, both sides are live and both `local.version` and `remote.version` are higher than `syncedVersion` (or the record has no `syncedVersion` but exists on both sides with different content), both devices changed the record since the last sync. The winner is chosen as above, and the result includes a "change overwritten" notice naming the record. If only one side changed, there is no notice.

The merge of one record, as a diagram:

```mermaid
flowchart TD
    start(["Record id"]) --> both{"On both sides?"}
    both -- no --> take["Take it over as it is"]
    both -- yes --> state{"Deleted?"}
    state -- "both live or both deleted" --> ver{"Versions differ?"}
    ver -- yes --> winV["Higher version wins"]
    ver -- no --> ts{"updatedAt differs?"}
    ts -- yes --> winT["Later updatedAt wins"]
    ts -- no --> winD["Higher updatedBy wins"]
    winV & winT & winD --> conc{"Both live and both sides<br/>changed since syncedVersion?"}
    conc -- yes --> over["Notice: change overwritten"]
    conc -- no --> quiet(["No notice"])
    state -- "one deleted, one live" --> del{"Later updatedAt<br/>(equal: higher updatedBy)"}
    del -- change --> live["Live record wins,<br/>deletion cancelled, notice"]
    del -- deletion --> dead["Stays deleted, notice"]
    live -.-> cascade["Cascade restore<br/>of its children"]
```

### Cascade Restore
A cascade deletion gives the parent and its children the same `deletedAt` (see [data model](../03-domain/data-model.md#deleting)). When rule 2 cancels the deletion of a parent, its children deleted in the same cascade come back too ([ADR 0010](../07-decisions/0010-deleted-references-and-cascade-restore.md)).

After the per-record merge, for every parent whose deletion was cancelled, and for every child record that is live on one side and a tombstone on the other:

- If the child's hard reference (taken from its live side) points to that parent, and the child's tombstone has the same `deletedAt` as the parent's cancelled tombstone, the live child wins.
- The restored child gets `version` = the higher `version` of both sides + 1, `updatedAt` and `updatedBy` of the parent's winning record. This makes the restore a change later than the deletion, so every other device keeps it too, and the result stays the same no matter which side is local.
- The parent's notice lists how many records were restored with it. A child that another device already restored (it arrives live and later than its tombstone) counts towards the parent's notice and gets no notice of its own.

Children deleted on their own (with a different `deletedAt`) stay deleted. A child that is a tombstone on both sides cannot be restored, because tombstones keep no content.

Example with one colony C and one inspection I:

```mermaid
sequenceDiagram
    participant A as Device A
    participant F as Sync file
    participant B as Device B
    Note over A,B: C (version 2) and I (version 1) synced on both devices
    A->>A: 10:00 delete C (cascade)<br/>C v3 and I v2 become tombstones, deletedAt 10:00
    A->>F: Sync, file holds both tombstones
    B->>B: 11:00 edit C while offline, C v3 live
    B->>F: Sync
    Note over B: Rule 2 for C: change 11:00 is later than deletion 10:00, C stays live
    Note over B: Cascade restore for I: tombstone has the same deletedAt as C<br/>I live with v3, updatedAt 11:00, updatedBy B
    B->>F: Write C and I live, notice "1 record restored"
    F->>A: Next sync: C and I are later than the tombstones, both come back
```

After a successful sync, `syncedVersion` of every record is set to its merged `version`.

A tombstone that arrives from the file for a record this device never had is not stored locally, because a tombstone has no content to fill the record's columns. It is not lost: the merged state, including that tombstone, is written back to the file. A tombstone that wins over a local live record keeps the local content in the database, with the tombstone's common fields.

Rules for the merge function:
- The result is the same regardless of which side is "local" and which is "remote" (apart from the notices).
- Merging a result with either input again changes nothing.

### Checks After the Merge
These produce notices but do not change data automatically:
- Two open placements for the same colony or the same hive
- Placements of the same colony or the same hive whose periods overlap (SY-19); "hive on a date" then uses the placement with the latest start
- Two live hives with the same `number`
- Live records whose parent (the target of a hard reference, see [data model](../03-domain/data-model.md#references)) is deleted, e.g. an inspection of a deleted colony. They stay hidden in the UI and do not bring the parent back.
- Open placements in a deleted hive

## Tombstone Cleanup
- During each sync, tombstones whose `deletedAt` is more than 180 days old are removed from the local database and from the file.
- If this device's own `lastSyncAt` in `devices` of the sync file is more than 180 days old, the app shows a notice that data may be missing. The sync still runs.
- A device that is not listed in `devices` yet (first sync) gets no notice.
- *Added 2026-12-17 ([ADR 0128](../07-decisions/0128-long-absence-device-list-and-wrong-clock.md)):* when this device's `lastSyncAt` in the file is older than 180 days, a local record that is missing from every file read and has `version` = `syncedVersion` is removed locally, because its tombstone was cleaned up meanwhile (SY-35). Such a run reads all year files, and skips this rule while a year file is missing.
- Entries of `devices` whose `lastSyncAt` is more than 360 days old are left out when the file is written (SY-38).
- A local deletion not synced yet with `deletedAt` older than 180 days gets the time of the run as `deletedAt` and `updatedAt` and its `version` one higher (SY-36). When the time of the run is more than a day before the latest `lastSyncAt` in `devices`, the notice "the date of this phone seems wrong" is given.

## A Sync Run
1. **Read** the file through SAF. If it does not exist, start from an empty file.
   - **Unchanged:** if the file is the one remembered at this device's last successful sync (same fingerprint), no local record changed since (`version` = `syncedVersion` everywhere) and this device's `lastSyncAt` in it is less than a day old, the run ends here as a successful sync. Nothing is merged, saved or written; the notices of the last sync stay ([ADR 0039](../07-decisions/0039-skip-unchanged-sync.md)).
2. **Check** `format` and `formatVersion`:
   - Not a HiveDirector file, or unreadable JSON: stop, show "Sync file damaged", do not write. Local data stays unchanged.
   - `formatVersion` newer than the app supports: stop, ask the user to update the app, do not write.
   - Older `formatVersion`: upgrade the content in memory, step by step (1→2→3…).
3. **Merge** local records with the file's records. The files read (main file, year files, conflict copies) are first reduced to one record per `id` with rules 1 and 2 of the merge, in that order, as if each were a device of its own; the result is then merged with the local records (SY-31). Before that, a local deletion that is not synced yet and dated before the cutoff of step 5 gets the time of the run (SY-36), and after a long absence the records deleted and cleaned up elsewhere are removed (SY-35, see [tombstone cleanup](#tombstone-cleanup)).
4. **Save locally** in one database transaction, including step 5. `syncedVersion = version` is set only for the records that are in the files read exactly as merged; the others keep their `syncedVersion` ([ADR 0125](../07-decisions/0125-synced-only-after-the-file-is-written.md)).
5. **Clean up** tombstones older than 180 days.
6. **Write** the file with the merged state, the current `formatVersion`, and this device's `lastSyncAt`. Every file is written under a temporary name and then renamed (SY-33, [ADR 0126](../07-decisions/0126-sync-files-written-under-a-temporary-name.md)).
7. **Verify** by reading the file back and comparing it with what was written. On a mismatch, show a notice. The next sync repairs it.
8. **Stamp** in a second transaction `syncedVersion = version` for the records left in step 4 whose `version` did not change meanwhile (SY-30). A run that stops before (folder lost, a write fails, an unexpected error) leaves them unsynced, so the next run writes them.
9. **Remember** the fingerprint of the file now in the folder (SHA-256 of its text with the format version), this device's `lastSyncAt` in it and the fingerprints and stamps of the year files, for the shortcut in step 1. A mismatch in step 7 forgets it. A run that stops early leaves the folder unchanged, so what was remembered stays true.

An unexpected error in any step ends the folder's run with "Sync interrupted" (SY-32): the error goes to the error log, the other folders still run, and nothing is stamped.

If the folder permission is gone or the folder was moved, the run stops at step 1 and the app shows "Connection lost" (see requirements).

```mermaid
flowchart TD
    read["1. Read file through SAF<br/>(missing: start empty)"]
    read -- folder gone --> lost(["Stop: Connection lost"])
    read -- "unchanged, nothing local, less than a day" --> same(["Done: nothing to do"])
    read --> check{"2. format and<br/>formatVersion"}
    check -- "not HiveDirector or broken JSON" --> damaged(["Stop: Sync file damaged, no write"])
    check -- newer than the app --> update(["Stop: ask to update the app, no write"])
    check -- older --> upgrade["Upgrade in memory, step by step"]
    check -- current --> merge
    upgrade --> merge["3. Merge local and file records"]
    merge --> save
    subgraph tx ["One database transaction"]
        save["4. Save locally"] --> clean["5. Remove tombstones<br/>older than 180 days"]
    end
    clean --> write["6. Write file with lastSyncAt"]
    write --> verify{"7. Read back:<br/>same as written?"}
    verify -- yes --> ok(["8. Stamp as synced, 9. remember the file, done"])
    verify -- no --> mismatch(["Notice, next sync repairs it"])
```

### Triggers
- When the app is opened
- After every local change, debounced by 5 seconds so a series of edits produces one sync. Only changes not synced yet (`version` ≠ `syncedVersion`) count, so the sync's own writes do not start another run.
- Manually from the sync screen

Only one sync runs at a time. A trigger during a running sync schedules one more run afterwards.

### Concurrent Writes
SAF gives no file locking. Two devices can write at nearly the same time:
- If one overwrites the other's file, nothing is lost: the overwritten device still has its changes locally and pushes them on its next sync.
- Some cloud apps create conflict copies (e.g. `hivedirector-bees (1).json.gz`). From format 24 the app reads them as further input of the merge ([format 24](#format-24), SY-26).
- A file is written as `<name>.tmp` and renamed when complete, so a write that is interrupted leaves the old file (SY-33). A file larger than 32 MB, or one that unpacks to more than 128 MB, is damaged (SY-37).
- A year file is skipped (SY-24) only while its fingerprint in the main file and its stamp in the folder (size and time of the last change) are the ones remembered (SY-39), so a year file written by a run that stopped before the main file is read.

## Format Versions
- Every change to this format increases `formatVersion` and adds one upgrade step with a unit test, like a Room migration.
- After an upgrade, the file is written at the new version. Devices with an older app can then no longer write until they are updated, and they say so.

| Version | Change |
|---|---|
| 1 | First version |
| 2 | M12 (0.11): new file name, compact JSON with gzip, areas; format 1 is no longer read |
| 3 | M13: the record kinds of working at the apiary, see [format 3](#format-3); files of format 2 are upgraded |
| 4 | M16: hive types, see [format 4](#format-4); files of format 3 are upgraded |
| 5 | M17: templates, see [format 5](#format-5); files of format 4 are upgraded |
| 6 | M19: honey removals, see [format 6](#format-6); files of format 5 are upgraded |
| 7 | M20: label sizes, prefixes and container types, see [format 7](#format-7); files of format 6 are upgraded |
| 8 | M22: tasks of containers, see [format 8](#format-8); files of format 7 are upgraded |
| 9 | M24: attachments and medicine purchases, see [format 9](#format-9); files of format 8 are upgraded |
| 10 | M25: vehicles, the person file with time entries and trips, see [format 10](#format-10); files of format 9 are upgraded |
| 11 | M26: honey quality, see [format 11](#format-11); files of format 10 are upgraded |
| 12 | M29: contacts of the apiaries, see [format 12](#format-12); files of format 11 are upgraded |
| 13 | M27: stock items and bookings, the business file, see [format 13](#format-13); files of format 12 are upgraded |
| 14 | M28: queens and their assignments, see [format 14](#format-14); files of format 13 are upgraded |
| 15 | M28: needle and powdered sugar tests, breeding exclusion of a colony, see [format 15](#format-15); files of format 14 are upgraded |
| 16 | M28: gentleness, calmness and swarm tendency of inspections and their templates, see [format 16](#format-16); files of format 15 are upgraded |
| 17 | M28: the yearly breeding assessment of a colony, see [format 17](#format-17); files of format 16 are upgraded |
| 18 | M28: the Körung results of the queens, see [format 18](#format-18); files of format 17 are upgraded |
| 19 | M28: the reports of the Körung results as attachments, see [format 19](#format-19); files of format 18 are upgraded |
| 20 | M30: the colony formations, see [format 20](#format-20); files of format 19 are upgraded |
| 21 | Combs given and taken at an inspection, see [format 21](#format-21); files of format 20 are upgraded |
| 22 | Combs and boxes as records of their own, see [format 22](#format-22); files of format 21 are upgraded |
| 23 | `inspectionSkippedOn` on the colony (RM-42), see [format 23](#format-23); files of format 22 are upgraded |
| 24 | M34: year files and conflict copies of the beekeeping area, see [format 24](#format-24); files of format 23 are upgraded |
| 25 | `createdBy` on time entries and trips (TT-06, VL-07), see [format 25](#format-25); files of format 24 are upgraded |
| 26 | M35: feedings and feeding templates (FD-15), see [format 26](#format-26); files of format 25 are upgraded |
| 27 | M37: calendar events (CA-17), see [format 27](#format-27); files of format 26 are upgraded |
| 28 | M43: mating stations, rearing series and mating nucs (RS-21), see [format 28](#format-28); files of format 27 are upgraded |
| 29 | Home as start or destination of a trip (VL-10), see [format 29](#format-29); files of format 28 are upgraded |

## Format 2
Decided in [ADR 0032](../07-decisions/0032-sync-format-2.md); the app had not been released, so there is no upgrade step from format 1: a file `hivedirector-sync.json` is not looked at, and content of format 1 is reported as damaged (LO-03).

- **Areas.** The beekeeping data is in `hivedirector-bees.json.gz` in the folder the operation shares. Each person's trips and working hours will be in `hivedirector-person-<person id>.json.gz` in that person's folder, the business data in `hivedirector-business.json.gz` in the management's folder; these two come with the business modules. Each file is merged on its own with the rules above. Records refer across areas only from person and business data to beekeeping data.
- **Encoding.** Compact JSON without indentation, in the same deterministic order as format 1, compressed with gzip. `formatVersion` is 2. *Done in M12.*
- **Writing.** Only records the merge changed are written to the database, and the file is only written when its records change or this device's last sync in it is more than a day old (LO-02). *Done in M12.*

## Format 3
Format 2 was released with 0.11, before the record kinds of M13 were added. They come as format 3 with an upgrade step from format 2, so the file of a 0.11 device is read and then written as format 3; devices with 0.11 then ask for an update and do not write (SY-08). All record kinds of M13 are added to format 3 before its first release, without another version.

- **Record kinds of the beekeeping file.** As format 2, plus `persons` ([working at the apiary](../02-features/working-at-the-apiary.md), WA-01) and `hiveStays` (WA-11); `reminders` becomes `tasks` with `apiaryId` and `personId` (WA-03); inspections and treatments gain `personId` (WA-02); `hives` lose `apiaryId` (WA-11). See the [data model](../03-domain/data-model.md#history-of-the-model).
- **Upgrade from format 2.** The array `reminders` is renamed to `tasks`, and every task gets `apiaryId` and `personId` as `null`; inspections and treatments get `personId` as `null`; `persons` starts empty. *With WA-11:* every live hive with an `apiaryId` gets an open stay at that apiary from the date of its `updatedAt`, and `apiaryId` is removed.
- **Checks.** Overlapping stays of one hive, and two open stays of one hive, are shown as notices like placements (SY-10, SY-19).

## Format 4
Adds the hive types of M16 ([hive types and labels](../02-features/hive-types-and-labels.md), [ADR 0042](../07-decisions/0042-hive-types-as-codes-and-own-records.md)). *Done in M16 (0.15).*

- **Record kinds.** As format 3, plus `ownHiveTypes` with `name` and `colour` ([ADR 0047](../07-decisions/0047-label-colour-by-hive-type.md)), written after all other arrays; `hives` gain `type` and `ownTypeId`.
- **Upgrade from format 3.** Every hive gets `type` and `ownTypeId` as `null`; `ownHiveTypes` starts empty.
- **Checks.** A hive with both `type` and `ownTypeId` set, which only a damaged file can contain, keeps `type` and is listed in the sync notice.

## Format 5
Adds the templates of M17 ([templates and quick actions](../02-features/templates-and-quick-actions.md)). *Done in M17 (0.16).*

- **Record kinds.** As format 4, plus `templates`, written after all other arrays. Each template has `kind`, `name`, `position`, `quickAction` and then every field of every kind (`product`, `dose`, `lengthDays`, `withdrawalDays`, `title`, `dueInDays`, `personId`, the inspection values, `notes`); the fields of another kind are `null`.
- **Upgrade from format 4.** `templates` starts empty.

## Format 6
Adds the honey removal of M19 ([honey harvest](../02-features/harvest.md), [ADR 0055](../07-decisions/0055-honey-removal-at-the-colony-batch-after-the-extraction.md), [ADR 0056](../07-decisions/0056-all-hive-types-editable-through-synced-settings.md), [ADR 0057](../07-decisions/0057-extractions-and-containers.md)). *Done in M19 (0.18).*

- **Record kinds.** As format 5, plus `hiveTypeSettings`, `harvestRemovals`, `harvestExtractions` and `harvestContainers`, written after all other arrays in this order. `hiveTypeSettings` has `code`, `name`, `colour`, `removalAllowed` and `combWeightGrams`, a null field keeping the default of the type; `harvestRemovals` has `colonyId`, `date`, `combs`, `amountGrams`, `amountEntered`, `honeyType`, `personId` and `extractionId`; `harvestExtractions` has `batchId`, `date`, `personId` and `amountGrams`; `harvestContainers` has `name`. `ownHiveTypes` gain `removalAllowed` and `combWeightGrams`, `harvestBatches` gain `containerId` and `emptiedOn`.
- **Upgrade from format 5.** The four new arrays start empty; every own type gets `removalAllowed` true and `combWeightGrams` null; every batch gets `containerId` and `emptiedOn` as `null`.
- **Checks.** A removal whose extraction is deleted counts as open; an extraction of a deleted batch is hidden with the batch (cascade, SY-18).

## Format 7
Adds the label size and prefix per type and the container types of M20 ([hive types and labels](../02-features/hive-types-and-labels.md), [honey harvest](../02-features/harvest.md), [ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)).

- **Record kinds.** As format 6, plus `containerTypes`, written after all other arrays, with `name`, `prefix`, `labelWidthMm` and `labelHeightMm`. Own types and hive type settings get `prefix`, `labelWidthMm` and `labelHeightMm` after their other fields, a null field of a setting keeping the default of the type; containers get `typeId`.
- **Upgrade from format 6.** `containerTypes` starts empty; every own type gets the first two characters of its name in capitals and `-` as `prefix` and `null` sizes; every hive type setting gets `null` for the three fields; every container gets `typeId` as `null`.
- **Checks.** A container whose type is deleted shows "deleted type" (HV-28).

## Format 8
Adds the tasks of containers of M22 ([honey harvest](../02-features/harvest.md), [ADR 0064](../07-decisions/0064-tasks-of-apiaries-and-containers.md)). *Done in M22.*

- **Record kinds.** As format 7; tasks get `containerId` after their other fields.
- **Upgrade from format 7.** Every task gets `containerId` as `null`.
- **Checks.** A task whose container is deleted shows "deleted container" (HV-30).

## Format 9
Adds the attachments of M24 ([attachments and register](../02-features/attachments-and-register.md), [ADR 0069](../07-decisions/0069-attachments-as-files-next-to-the-sync-file.md)).

- **Record kinds.** As format 8, plus `attachments` and `medicinePurchases`, written after all other arrays in this order. `attachments` has `inspectionId`, `purchaseId`, `kind`, `hash`, `mimeType`, `sizeBytes`, `fileName` and `position`; `medicinePurchases` has `product`, `activeIngredient`, `batchNumber`, `purchasedOn`, `supplier`, `quantity` and `notes`. `treatments` gain `purchaseId` after their other fields.
- **Upgrade from format 8.** The two new arrays start empty; every treatment gets `purchaseId` as `null`.
- **Files.** The content of an attachment is the file `attachments/<hash>.<ending>` in the folder of the sync file (`.jpg` for `image/jpeg`, `.pdf` for `application/pdf`). It is not part of the JSON and not merged: a name is the SHA-256 of the content, so a file never changes. A sync run (1) writes the files of local attachments that are not in the folder yet, (2) merges and writes the sync file, (3) loads the files of attachments that are missing on the device and checks their hash (AT-04 to AT-06). A failed load does not fail the sync; it is tried again in the next run. Every run writes again the files of local attachments that the folder lacks. After the tombstone cleanup, files that no attachment record refers to any more are removed from the device, and from the folder when they were last changed more than a week ago, because the device that wrote a file lists it in the sync file only a little later (AT-08). A file without a known time of change stays.
- **Checks.** An attachment whose parent is deleted is hidden with it (cascade, AT-09; SY-15 for one that arrives later).

## Format 10
Adds the business area of M25 ([business area](../02-features/business-area.md), [ADR 0070](../07-decisions/0070-person-folders-and-vehicles-in-the-beekeeping-file.md)).

- **Header.** Every file gets `area` (`bees` or `person`) after `formatVersion`; a person file gets `personId` after it. A file whose `area` or `personId` does not match the folder it was connected as is rejected like a damaged file (SY-07) and not written.
- **Beekeeping file** (`hivedirector-bees.json.gz`). As format 9, plus the array `vehicles` (`name`, `plate`, `active`), written last.
- **Person file** (`hivedirector-person-<person id>.json.gz`, BU-04). The same structure with the header, `devices` and the arrays `timeEntries` (`personId`, `date`, `durationMinutes`, `activity`, `apiaryId`, `colonyId`, `notes`) and `trips` (`personId`, `vehicleId`, `date`, `distanceKm`, `startKm`, `endKm`, `fromApiaryId`, `fromText`, `toApiaryId`, `toText`, `purpose`, then `createdBy`, `fromHome` and `toHome`), in this order. It contains only records with its `personId`; records of other persons are not written to it and, if found in it, are ignored.
- **Upgrade from format 9.** The beekeeping file gets `area` `bees` and an empty `vehicles`. There are no person files before format 10.
- **Merge and run.** Each connected folder is merged with the rules of the [merge](#merge) on its own; a sync run does this folder by folder, and a failing folder does not stop the others (BU-06). The tombstone cleanup runs for all files. Soft references into the beekeeping file are not checked across files (BU-07).

## Format 11
Adds the honey quality of M26 ([honey quality](../02-features/honey-quality.md), [ADR 0074](../07-decisions/0074-honey-quality-data-in-the-free-harvest.md)).

- **Beekeeping file.** As format 10. `harvestBatches` gain `qualityClass` (text or `null`) and `qualityMark` (Boolean) after their other fields; `harvestExtractions` gain `waterMilli` (number or `null`) after `amountGrams`. New arrays `harvestAnalyses` (`batchId`, `date`, `lab`, `waterMilli`, `hmfMilli`, `diastaseMilli`, `sugarSumMilli`, `sucroseMilli`, `insolubleMilli`, `freeAcidsMilli`, `conductivityMilli`, `notes`), `harvestFillings` (`batchId`, `date`, `jars`, `labelFrom`, `labelTo`, `jarGrams`, `notes`) `harvestLiquefactions` (`batchId`, `date`, `honeyCelsius`, `device`, `deviceCelsius`, `notes`) and `harvestCleanings` (`date`, `cleaned`, `checked`, `agent`, `personId`, `notes`), written after `vehicles` in this order. `attachments` gain `analysisId` after `purchaseId`; the kind `LAB_REPORT` is new. The person files do not change.
- **Upgrade from format 10.** The four arrays start empty; every batch gets `qualityClass` `null` and `qualityMark` `false`; every extraction gets `waterMilli` `null`; every attachment gets `analysisId` `null`.
- **Checks.** An analysis, filling or re-liquefying whose batch is deleted is hidden with it (cascade, HQ-12; SY-15 for one that arrives later), and so is a lab report whose analysis is deleted (AT-09).

## Format 12
Adds the contacts of the apiaries of M29 ([apiary contacts](../02-features/apiary-contacts.md)).

- **Beekeeping file.** As format 11, plus the array `contacts` (`name`, `phone`, `notes`), written after `harvestCleanings`; `apiaries` gain `contactId` (UUID or `null`) after their other fields. The person files do not change (AC-16).
- **Upgrade from format 11.** `contacts` starts empty; every apiary gets `contactId` `null`.
- **Checks.** An apiary whose contact is deleted keeps `contactId` and shows no contact (soft reference, AC-10, AC-12).

## Format 13
Adds the stock and the business file of M27 ([business area](../02-features/business-area.md), [ADR 0076](../07-decisions/0076-business-folder-and-stock-in-the-beekeeping-file.md)).

- **Header.** `area` may also be `business`.
- **Beekeeping file.** As format 12, plus the arrays `stockItems` (`name`, `kind`, `unit`, `minimumMilli`, `place`, `active`, `notes`) and `stockBookings` (`itemId`, `date`, `quantityMilli`, `reason`, `notes`), written after `contacts` in this order. `harvestFillings` gain `jarItemId`, `lidItemId` and `labelItemId` (UUID or `null`) after `jarGrams`.
- **Business file** (`hivedirector-business.json.gz`, BU-10). The same structure with the header, `devices` and the arrays `bookingSubcategories` (`category`, `name`), `bookings` (`type`, `date`, `category`, `subcategoryId`, `amountCents`, `vatPermille`, `description`, `stockBookingId`, `notes`), `products` (`name`, `honeyType`, `jarGrams`, `consumerPriceCents`, `retailerPriceCents`, `active`), `customers` (`name`, `retailer`, `phone`, `address`, `notes`, `active`), `sales` (`date`, `customerId`, `notes`), `saleLines` (`saleId`, `productId`, `batchId`, `jarGrams`, `jars`, `grams`, `unitPriceCents`, `vatPermille`), `honeyCorrections` (`batchId`, `date`, `jarGrams`, `jars`, `grams`, `reason`, `notes`) and `attachments` (as in the beekeeping file, with `bookingId` after `analysisId`), in this order. Attachments with a `bookingId` are written only to the business file and their files only to `attachments` next to it; the beekeeping file gains `bookingId` as `null` on its attachments.
- **Upgrade from format 12.** The two new arrays start empty; every filling gets the three item references `null`; every attachment gets `bookingId` `null`. There are no business files before format 13.
- **Checks.** A stock booking whose item is deleted is hidden with it, and so is a sale line whose sale is deleted and a receipt whose booking is deleted (cascade; SY-15 for one that arrives later). References from the business file into the beekeeping file are not checked across files (BU-07).
- **Disconnecting** the business folder removes the business records and their files from the device (BU-14).

## Format 14
Adds the queens of M28 ([queens and breeding](../02-features/queens-and-breeding.md), [ADR 0072](../07-decisions/0072-queen-as-a-record-of-its-own.md)).

- **Beekeeping file.** As format 13, plus the arrays `queens` (`studbookNumber`, `year`, `marked`, `clipped`, `breed`, `line`, `origin`, `status`, `statusDate`, `motherId`, `motherText`, `father`, `fatherQueenId`, `fatherText`, `mating`, `matingPlace`, `matingDate`, `notes`) and `queenAssignments` (`colonyId`, `queenId`, `from`, `to`), written after `stockBookings` in this order. `colonies` lose `queenYear`, `queenMarked` and `queenNotes`. The person files and the business file do not change.
- **Upgrade from format 13.** Every live colony with one of the three queen fields gets a queen and an open assignment as the database migration makes them ([data model](../03-domain/data-model.md#queenassignment), QN-15): same derived ids, same fields, start at the earliest `from` of the colony's live placements in the file or else the UTC date of its `updatedAt`. The three fields are then removed from every colony, tombstones included.
- **Checks.** An assignment is a child of its colony (cascade; SY-15 for one that arrives later). An assignment whose queen is deleted shows no queen. Two open assignments of one colony leave the one with the latest start as the current queen (QN-18).

## Format 15
Adds the Varroa tests and the breeding exclusion of M28 ([queens and breeding](../02-features/queens-and-breeding.md), BT-09 to BT-12).

- **Beekeeping file.** As format 14, plus the arrays `needleTests` (`colonyId`, `date`, `cellsTested`, `cellsCleared`) and `sugarTests` (`colonyId`, `date`, `grossWeightTenths`, `emptyWeightTenths`, `mites`), written after `queenAssignments` in this order, and the optional field `breedingExclusion` on `colonies`. The person files and the business file do not change.
- **Upgrade from format 14.** Nothing to convert: the arrays are empty and the field is absent.
- **Checks.** A test is a child of its colony (cascade; SY-15 for one that arrives later).

## Format 16
Adds the breeding traits of the inspection (M28, BT-01 to BT-05).

- **Beekeeping file.** As format 15, plus the optional fields `gentleness`, `calmness` and `swarmTendency` (whole half points, 2 to 8) at the end of each record of `inspections`, and the same three fields at the end of each inspection `templates` record. Person files and the business file do not change.
- **Upgrade from format 15.** The three fields are added empty to every live inspection and to every live inspection template.

## Format 17
Adds the yearly breeding assessment of a colony (M28, BT-06).

- **Beekeeping file.** As format 16, plus the array `breedingAssessments` (`colonyId`, `year`, `springDevelopment`, `earlyFlowStrength`, `winteringIn`, `winteringOut`; the two scores in half points, 2 to 8) after `sugarTests`. Person files and the business file do not change.
- **Upgrade from format 16.** Nothing to convert: the array is empty.
- **Checks.** An assessment is a child of its colony (cascade; SY-15 for one that arrives later). Two assessments of one colony and year can only come from an older device; both stay, the one with the latest `updatedAt` is shown.

## Format 18
Adds the Körung result of a queen (M28, KO-01, KO-02).

- **Beekeeping file.** As format 17, plus the array `koerungResults` (`queenId`, `date`, `kind`, `workers`, `drones`, `cubitalIndexHundredths`, `hantelIndexHundredths`, `discoidalShiftHundredths`, `counts`) after `breedingAssessments`; `counts` is an object from counter code to whole number. Person files and the business file do not change.
- **Upgrade from format 17.** Nothing to convert: the array is empty.
- **Checks.** A result is a child of its queen (cascade; SY-15 for one that arrives later).

## Format 19
Adds the reports of the Körung results (M28, KO-05).

- **Beekeeping file.** As format 18, but every record of `attachments` gains `koerungId` (UUID or `null`) after `bookingId`. The kind `KOERUNG_PAPER` is new. Person files and the business file do not change.
- **Upgrade from format 18.** Every attachment gets `koerungId` `null`.
- **Checks.** A report is a child of its Körung result (cascade; SY-15 for one that arrives later). The files lie in the folder `attachments` as for the other kinds (AT-04).

## Format 20
Adds the colony formation (M30, CF-09).

- **Beekeeping file.** As format 19, plus the array `colonyFormations` (`colonyId`, `kind`, `date`, `motherColonyId`, `broodFrames`, `foodFrames`, `queenGiven`, `queenId`, `source`, `notes`) after `koerungResults`. Person files and the business file do not change.
- **Upgrade from format 19.** Nothing to convert: the array is empty.
- **Checks.** A formation is a child of its colony (cascade; SY-15 for one that arrives later); the mother colony and the queen are soft references.

## Format 21
Adds the combs given and taken at an inspection (IN-14).

- **Beekeeping file.** As format 20, plus the optional fields `combsChange`, `foundationChange`, `broodCombsChange` and `foodCombsChange` (whole numbers from −30 to 30, never 0) at the end of each record of `inspections`, and the same four fields at the end of each inspection `templates` record. Person files and the business file do not change.
- **Upgrade from format 20.** The four fields are added empty to every live inspection and to every live inspection template.

## Format 22
Combs and boxes become records of their own (CB-01 to CB-08, [ADR 0084](../07-decisions/0084-combs-and-boxes-as-a-record-of-the-colony.md)).

- **Beekeeping file.** As format 21, without the four comb fields of `inspections` and of the inspection `templates`, plus the array `combChanges` (`colonyId`, `hiveId`, `date`, `combsChange`, `foundationChange`, `broodCombsChange`, `foodCombsChange`, `droneFramesChange`, `honeySupersChange`, `droneBroodCut`, `personId`, `notes`; the changes are whole numbers from −30 to 30, never 0) after `colonyFormations`. Person files and the business file do not change.
- **Upgrade from format 21.** Every live inspection with a comb field other than empty gives a record of `combChanges` with its `colonyId`, `hiveId`, `date`, `personId` and comb fields, `droneBroodCut` false, no notes, the id derived from the inspection's id (data model, [CombChange](../03-domain/data-model.md#combchange)), version 1 and the inspection's `updatedAt` and `updatedBy`. The comb fields are removed from all inspections and templates. The database migration to version 23 makes the same records, so a device that migrated and a file that was upgraded agree.
- **Checks.** A record is a child of its colony (cascade; SY-15 for one that arrives later); the hive and the person are soft references.

## Format 23
- **Colony.** Every colony gets `inspectionSkippedOn` (a date or `null`) after `breedingExclusion`. The upgrade from format 22 sets `null` in every live colony of the beekeeping file ([ADR 0087](../07-decisions/0087-skip-an-inspection-and-switch-inspection-reminders-off.md)).

## Format 24
Decided in [ADR 0090](../07-decisions/0090-sync-file-per-year-and-conflict-copies.md) (SY-22 to SY-27). The year files and the merge of conflict copies are in place (SY-22 to SY-26); deleting merged copies is in place too (SY-27).
- **Main file.** A new object `yearFiles` after `devices` lists the year files that exist: the year as key (ascending) and the SHA-256 of the file's text in lower-case hex as value. The upgrade from format 23 writes `{}` and then moves the records at the first sync that runs on the new version. Whenever a year file is written, the main file is written too, so it always carries the current fingerprints and the shortcut of [ADR 0039](../07-decisions/0039-skip-unchanged-sync.md) stays valid.
- **Year files.** `hivedirector-bees-<year>.json.gz`, in the folder of the main file, the same structure with `"area": "bees"` and the current `formatVersion`, `writtenAt` and `writtenBy` `null` (so the same records always give the same text and an unchanged file is not written again), no `devices` and no `yearFiles`, and the arrays of the dated kinds `inspections`, `treatments`, `needleTests`, `sugarTests`, `combChanges` and, from format 26, `feedings` only. A record belongs to the file of the year of its `date`; records dated in the current or the previous calendar year (by the device's date) stay in the main file. Tombstones always stay in the main file; they are removed after 180 days as before.
- **Merge.** All files are read; the records of all of them are merged by ID with the rules of format 1 as one set. After the merge each record is placed by its date. A file is written when the records placed in it differ from what was read; a year file is read again only when its fingerprint in the main file differs from the one this device saw at its last sync (the device keeps those locally, never in the file). A year file whose text does not match its listed fingerprint is merged all the same, and the next write lists the fingerprint it has.
- **Conflict copies.** Files in the folder whose name starts with the base name of a sync file (`hivedirector-bees`) and ends in `.json.gz`, but is not the name of a main or year file, are read as further input of the merge; a copy that is damaged or too new is skipped and noted in the sync notices (SY-26). A copy is read once: the device keeps locally, never in the file, the name and the stamp (size and time of the last change) of every copy it merged, and reads a copy again only when its stamp differs. A copy that is new or changed ends the shortcut of [ADR 0039](../07-decisions/0039-skip-unchanged-sync.md), so every run lists the folder first. The sync notice says how many copies were merged in that run. The app does not delete them; the sync screen deletes the merged ones on request (SY-27): the ones still in the folder whose stamp is the remembered one, after a confirmation that names the number. A deleted copy is forgotten; a copy that cannot be deleted stays and is offered again.
- **Tests.** The upgrade from format 23; a record that moves from the main file to a year file when the year turns; a record whose date changes into another year; a missing year file; a year file that did not change is not written; a conflict copy with a change and a deletion merges like a second device; the sizes of SY-25 with the reference data.

## Format 25
- **Time entries and trips.** Every time entry and trip gets `createdBy` (a device ID or `null`) after its last field. The upgrade from format 24 sets `null` ([ADR 0092](../07-decisions/0092-the-creating-device-may-change-an-entry-for-another-person.md)). The merge is unchanged: the field is part of the record that wins.

## Format 26
Decided in [ADR 0097](../07-decisions/0097-feeding-as-a-record-with-a-fixed-feed-list.md) (FD-15).
- **Beekeeping file.** A new array `feedings` after `combChanges`, with the fields `colonyId`, `hiveId`, `date`, `feed` (`SYRUP_1_1`, `SYRUP_3_2`, `INVERT_SYRUP`, `FONDANT`, `HONEY`, `POLLEN_SUBSTITUTE`, `OTHER`), `unit` (`LITRE`, `KILOGRAM`), `product`, `amountMilli` (thousandths of the unit or `null`), `personId` and `notes`. The upgrade from format 25 writes `[]`.
- **Templates.** Every live template gets `feed`, `unit` and `amountMilli` after `swarmTendency`; a template of the new kind `FEEDING` holds the feed there and its product in `product`. The upgrade from format 25 sets `null`.
- **Year files.** Feedings are the sixth dated kind of the year files (SY-22); a year file of format 25 without `feedings` is read as having none.
- **Tests.** The example file of format 26; the upgrade from format 25 for the main file, the year files and the templates; a file of format 25 is read without feedings.

## Format 27
Decided in [ADR 0098](../07-decisions/0098-calendar-shows-events-and-due-items-beside-the-tasks.md) (CA-17).
- **Beekeeping file.** A new array `calendarEvents` after `tasks`, with the fields `title`, `startDate`, `endDate` (a date or `null`), `startTime` (`"HH:mm"` or `null`), `apiaryId`, `colonyId` and `notes`. The upgrade from format 26 writes `[]`.
- **Year files.** Events are no dated kind of the year files (SY-22); they always stay in the main file.
- **Tests.** The example file of format 27; the upgrade from format 26; a file of format 26 is read without events; an event of a colony deleted on another device is deleted with it.

## Format 28
Decided in [ADR 0112](../07-decisions/0112-rearing-series-with-ordinary-tasks.md) and [ADR 0113](../07-decisions/0113-mating-stations-entered-by-hand.md) ([queen rearing](../02-features/queen-rearing.md), RS-21).

- **Beekeeping file.** New arrays `matingStations` (`name`, `number`, `droneColony`, `droneLine`, `seasonStart`, `seasonEnd`, `openings` with `weekday` (ISO number, 1 = Monday to 7 = Sunday), `from`, `to` (`"HH:mm"`), `openingDates` with `date`, `from`, `to`, `meetingPoint`, `feeCents`, `wardenName`, `wardenPhone`, `notes`), `rearingSeries` (`name`, `graftDate`, `breederQueenId`, `breederText`, `starterColonyId`, `finisherColonyId`, `grafted`, `accepted`, `capped`, `hatched`, `laying`, `steps` (objects with `step`, `day`, `on`), `matingStationId`, `matingStationName`, `droneColony`, `cancelledDate`, `notes`) and `rearingCells` (`seriesId`, `hiveId`, `label`, `givenDate`, `outcome`, `queenId`) after `calendarEvents`. Every task gets `rearingSeriesId` and `rearingStep`, every queen and colony formation `rearingSeriesId`, each after its last field. Stations come before the series that name them and series before their mating nucs. The upgrade from format 27 writes `[]` for the three arrays and `null` for the new fields of live records; person and business files are not changed.
- **Year files.** Series and mating nucs are no dated kind (SY-22); they stay in the main file.
- **Tests.** The example file of format 28; the upgrade from format 27; a file of format 27 is read without stations, series and mating nucs; a mating nuc of a series deleted on another device is deleted with it.

## Format 29
Decided in [ADR 0122](../07-decisions/0122-home-as-a-field-of-the-trip.md) (VL-10).

- **Person file.** Every trip gets `fromHome` and `toHome` (Boolean) after `createdBy`. The upgrade from format 28 writes `false` for live trips; beekeeping and business files are not changed.
- **Tests.** The upgrade from format 28; a trip with home is written and read again.

## Tests
Run against a fake file, never against real cloud storage.

Merge (JVM unit tests):
- Higher version wins
- Equal version: later timestamp wins
- Equal version and timestamp: device ID decides
- Deletion vs. later change: change wins, notice produced
- Change vs. later deletion: stays deleted, notice produced
- Both sides changed since the last sync: winner by version, "change overwritten" notice produced
- Only one side changed since the last sync: no notice
- Record only on one side is taken over
- Merge is symmetric and idempotent
- Cancelled deletion of a colony restores the children deleted in the same cascade, with a raised version
- Children deleted on their own stay deleted when the parent's deletion is cancelled
- A restored child wins on a third device that still has only the tombstone

File (JVM unit tests):
- Writing and reading again gives the same data
- Same data gives byte-identical output
- Example files for each format version are upgraded correctly
- Unknown `format`, broken JSON and newer `formatVersion` are rejected without writing
- Tombstones keep only common fields

Sync run (Robolectric with in-memory database and fake file):
- First sync with no file creates it
- Two devices sharing one fake file end up with the same data
- Tombstones older than 180 days are removed on both sides
- 180-day notice for a device that has not synced for too long
- Lost folder permission leaves local data unchanged
- A write that fails leaves the change unsynced, and the next run writes it (SY-30)
- A conflict copy older than the main file does not replace the newer record (SY-31)
- An unexpected error ends in "Sync interrupted" and does not stop the other folders (SY-32)
- A device back after 200 days removes a record deleted and cleaned up meanwhile and keeps the one it changed (SY-35)
