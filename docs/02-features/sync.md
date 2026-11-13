# Feature – Sync

As of: 2026-11-12. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

This document describes sync from the user's point of view. The file layout, merge algorithm and sync run are in the [sync format](../04-architecture/sync-format.md). Decisions: [ADR 0001](../07-decisions/0001-no-backend-file-sync.md), [ADR 0002](../07-decisions/0002-saf-instead-of-drive-api.md), [ADR 0003](../07-decisions/0003-merge-by-version-counter.md).

Every device keeps all data in its own local database and works offline. Devices meet only in one shared file:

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
| SY-21 | Android's backup and the transfer to a new phone carry the records and the settings, but not this device's sync state: the device ID, the sync folder, the last sync and its notices. A restored app gets a new device ID, so two phones never look like one device to the sync, and the sync folder is chosen again ([ADR 0026](../07-decisions/0026-android-backup-without-device-state.md)). |

## Out of Scope
- Direct WebDAV, Dropbox or OneDrive SDK integration (later, see [requirements](../01-product/requirements.md#later))
- Merging cloud conflict copies
- Background sync while the app is closed
