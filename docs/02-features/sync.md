# Feature – Sync

As of: 2026-12-17. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

This document describes sync from the user's point of view. The file layout, merge algorithm and sync run are in the [sync format](../04-architecture/sync-format.md). Decisions: [ADR 0001](../07-decisions/0001-no-backend-file-sync.md), [ADR 0002](../07-decisions/0002-saf-instead-of-drive-api.md), [ADR 0003](../07-decisions/0003-merge-by-version-counter.md), [ADR 0125](../07-decisions/0125-synced-only-after-the-file-is-written.md), [ADR 0126](../07-decisions/0126-sync-files-written-under-a-temporary-name.md), [ADR 0128](../07-decisions/0128-long-absence-device-list-and-wrong-clock.md).

Every device keeps all data in its own local database and works offline. Devices meet only in one shared file (and, for older records, one file per year next to it, SY-22):

```mermaid
flowchart LR
    subgraph p1 ["Person 1"]
        phone1["Phone"]
        tablet1["Tablet"]
    end
    subgraph p2 ["Person 2"]
        phone2["Phone"]
    end
    subgraph cloud ["Folder in the user's cloud storage"]
        file[("hivedirector-bees.json.gz")]
    end
    phone1 <-- SAF --> file
    tablet1 <-- SAF --> file
    phone2 <-- SAF --> file
```

## User Stories
- As a beekeeper with a phone and a tablet, I see the same data on both devices.
- As a beekeeping operation, several of us work with the same data, each on our own device.
- As a beekeeper, I choose where my data is stored, without creating an account.
- As a beekeeper, I am told when a sync changed something I need to know about.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| SY-01 | Sync is optional. Without a sync folder the app works fully offline. |
| SY-02 | The user selects the sync folder through the system folder dialog. The permission is persisted across restarts. |
| SY-03 | Any folder offered by the system dialog works, including Google Drive and folder providers of Nextcloud or OneDrive apps. |
| SY-04 | Sync runs when the app is opened, 5 seconds after the last local change, and when the user starts it manually. *Changed 2026-11-01:* previously "a few seconds". |
| SY-05 | Only one sync runs at a time. A trigger during a running sync schedules exactly one more run afterwards. |
| SY-06 | If the folder permission is gone or the folder was moved, the app shows "Connection lost" and asks for a new folder. Local data stays unchanged. |
| SY-07 | If the sync file is damaged or not a HiveDirector file, the app shows "Sync file damaged" and does not write. Local data stays unchanged. |
| SY-08 | If the sync file was written by a newer app version, the app asks the user to update and does not write. |
| SY-09 | When a deletion is cancelled by a later change, or a change is lost to a later deletion, the user gets a notice naming the record. |
| SY-10 | Two open placements for one colony or hive, open placements in a deleted hive, duplicate hive numbers, and live records with a deleted parent are shown as notices. |
| SY-11 | If this device has not synced for more than 180 days, the user is told that data may be missing. The sync still runs. |
| SY-12 | The sync screen shows the selected folder, the time of the last successful sync, and the current state (idle, running, error). |
| SY-13 | The user can disconnect the sync folder. Local data stays. Person folders (BU-04 to BU-08, [business area](business-area.md)) are further folders with the same rules. |
| SY-14 | Settings that are device-local (see [data model](../03-domain/data-model.md#device-local-data-not-synced)) are never written to the sync file. |
| SY-15 | A live record whose parent (the target of a hard reference, see [data model](../03-domain/data-model.md#references)) is deleted (e.g. an inspection added on one device after the colony was deleted on another) stays hidden and is listed in the sync notice. It does not bring the parent back. |
| SY-16 | Several people can use the same sync folder (shared through their cloud storage), each on their own devices. No HiveDirector account is involved. |
| SY-17 | When both this device and another device changed the same record since this device's last sync, the merge keeps the winner and the user gets a notice "change overwritten" naming the record. |
| SY-18 | When the deletion of a colony or harvest batch is cancelled by a later change, the records deleted together with it come back too. Records that were deleted on their own stay deleted. The notice says how many records were restored. |
| SY-19 | Placements of one colony or one hive whose periods overlap after a merge are shown as a notice. The app does not resolve them automatically; for "hive on a date" the placement with the latest start applies (IN-06). |
| SY-20 | The notices of the last sync stay on the sync screen until the next sync replaces them, also after a restart. While there are unread notices, "More" and its sync entry show a dot. |
| SY-21 | Android's backup and the transfer to a new phone carry the records and the settings, but not the map tile cache (AM-09) and not this device's sync state: the device ID, the sync folder, the last sync and its notices. A restored app gets a new device ID, so two phones never look like one device to the sync, and the sync folder is chosen again ([ADR 0026](../07-decisions/0026-android-backup-without-device-state.md)). |
| SY-22 | From format 24 ([ADR 0090](../07-decisions/0090-sync-file-per-year-and-conflict-copies.md)) the inspections, treatments, needle tests, sugar tests, comb changes and (*added 2026-11-26*, FD-15) feedings dated before the previous calendar year are kept in a file per year, `hivedirector-bees-<year>.json.gz`, next to `hivedirector-bees.json.gz`. The main file keeps everything else and names the year files. The user sees no difference. |
| SY-23 | A sync run merges the main file and the year files as one set of records. A record found in the wrong file is written to the right one; no record is lost or doubled. A year file that is missing is not damaged (SY-07): its records are written again from the local data. |
| SY-24 | A file is written only when its content changed: a change to a record of the current year writes the main file only, and with nothing changed no file is written (LO-02). A year file whose fingerprint, listed in the main file, is the one this device saw at its last sync is not read again. |
| SY-25 | With the ten-year reference data ([ADR 0089](../07-decisions/0089-reference-data-of-ten-years.md)) the main file is smaller than 4 MB and every year file smaller than 2 MB. |
| SY-26 | A file in the folder named like a sync file with something added by the cloud app, for example `hivedirector-bees (1).json.gz`, is read as a conflict copy and merged like the file itself. The sync notice says how many conflict copies were merged. |
| SY-27 | The sync screen offers to delete the merged conflict copies, after a confirmation that names how many files go. The app never deletes a file in the folder on its own. |
| SY-28 | A conflict copy that is damaged or needs a newer app is skipped once and remembered as seen: while it is unchanged and nothing else changed, a sync takes the shortcut of [ADR 0039](../07-decisions/0039-skip-unchanged-sync.md) and does not read it again. A copy that changed, or a copy that was skipped by an older app version, is read again. A skipped copy is never offered for deletion (SY-27). |
| SY-29 | The attachments (`files/attachments`) are not in Android's backup and not in the transfer to a new phone; they come back from the sync folder (AT-05). When the local database, with its write-ahead log, is larger than 20 MB, the sync screen shows a notice that Android's backup may not carry the records any more and that the sync folder is the backup. The notice is shown whether or not a folder is connected; without a folder it says to connect one. It names no figure of Android ([ADR 0091](../07-decisions/0091-attachments-not-in-the-android-backup.md)). |
| SY-30 | *Added 2026-12-17 ([ADR 0125](../07-decisions/0125-synced-only-after-the-file-is-written.md), [#297](https://github.com/oswin02/HiveDirector/issues/297)):* A change counts as synced only once the sync file that holds it is written. When a sync stops before that, for example because the file cannot be written, the change stays unsynced and the next sync writes it to the file, also when nothing else changed. |
| SY-31 | *Added 2026-12-17 ([#298](https://github.com/oswin02/HiveDirector/issues/298)):* When a record is in several files of the folder (the main file, a year file, a conflict copy), the merge rules decide between them as between two devices. An older version in a conflict copy or a year file never replaces a newer one. |
| SY-32 | *Added 2026-12-17 ([#299](https://github.com/oswin02/HiveDirector/issues/299)):* An unexpected error during a sync never closes the app. The folder's sync ends with "Sync interrupted", the error goes to the error report, the changes on this device stay unsynced, and the next sync tries again. The other folders still sync (BU-06). |
| SY-33 | *Added 2026-12-17 ([ADR 0126](../07-decisions/0126-sync-files-written-under-a-temporary-name.md), [#301](https://github.com/oswin02/HiveDirector/issues/301)):* A sync file and an attachment file are written under a temporary name first and then renamed, so a write that is interrupted never leaves a half-written file under the real name. Where the folder's app cannot rename a file, the file is written in place as before. An attachment file in the folder whose size differs from the one its record names is written again. |
| SY-34 | *Added 2026-12-17 ([ADR 0126](../07-decisions/0126-sync-files-written-under-a-temporary-name.md), [#301](https://github.com/oswin02/HiveDirector/issues/301)):* When the beekeeping sync file is damaged (SY-07), the sync screen offers "Rebuild sync file". After a confirmation that says the damaged file is replaced, the app writes a new file from the records on this device. The other devices add their records with their next sync. |
| SY-35 | *Added 2026-12-17 ([ADR 0128](../07-decisions/0128-long-absence-device-list-and-wrong-clock.md), [#302](https://github.com/oswin02/HiveDirector/issues/302)):* A device whose last sync in the file is more than 180 days old (SY-11) removes the records that are missing from the files and were not changed on it since its last sync: their deletion was cleaned up meanwhile (tombstone cleanup). Records it changed since are written to the file again. |
| SY-36 | *Added 2026-12-17 ([ADR 0128](../07-decisions/0128-long-absence-device-list-and-wrong-clock.md), [#302](https://github.com/oswin02/HiveDirector/issues/302)):* A deletion on this device that is not synced yet and dated more than 180 days before the sync (the phone's clock was wrong) gets the time of the sync, so the tombstone cleanup does not undo it. When the phone's clock is more than a day behind the latest sync in the file, the sync notice says that the date of the phone seems wrong. |
| SY-37 | *Added 2026-12-17 ([#302](https://github.com/oswin02/HiveDirector/issues/302)):* A sync file larger than 32 MB, or one that unpacks to more than 128 MB, counts as damaged (SY-07); a conflict copy of that size is skipped (SY-28). |
| SY-38 | *Added 2026-12-17 ([ADR 0128](../07-decisions/0128-long-absence-device-list-and-wrong-clock.md), [#302](https://github.com/oswin02/HiveDirector/issues/302)):* A device whose last sync is more than 360 days old is removed from the list of devices in the file. |
| SY-39 | *Added 2026-12-17 ([#302](https://github.com/oswin02/HiveDirector/issues/302)):* A year file is not read again (SY-24) only while both its fingerprint in the main file and its stamp in the folder (size and time of the last change) are the ones this device saw at its last sync. A year file written by a sync that stopped before the main file is therefore read by the other devices. |

## Out of Scope
- Direct WebDAV, Dropbox or OneDrive SDK integration (later, see [requirements](../01-product/requirements.md#later))
- Background sync while the app is closed
