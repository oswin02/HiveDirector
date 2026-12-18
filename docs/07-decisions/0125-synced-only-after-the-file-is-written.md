# 0125 – A Change Counts as Synced Only After the File Is Written

Date: 2026-12-17. Status: accepted. Refines step 4 of the sync run of [ADR 0003](0003-merge-by-version-counter.md) and the shortcut of [ADR 0039](0039-skip-unchanged-sync.md).

## Context
A sync run saved the merged records and set `syncedVersion = version` in step 4, before the attachments, the year files and the main file were written ([#297](https://github.com/oswin02/HiveDirector/issues/297)). When a later write failed, the local change was already marked as synced although it never reached the file. The next run could take the shortcut of ADR 0039 (nothing unsynced, file unchanged), so the change stayed off the file for up to a day; another device that changed the same record meanwhile got the same version number, and one of the two edits was lost without the "change overwritten" notice (SY-17). The data model defines `syncedVersion` as the version "after the last successful sync".

## Decision
- **Two steps.** Step 4 saves the merged records as before, but sets `syncedVersion = version` only for the records that are in the files read in this run exactly as merged (they are in the folder already). Every other record keeps the `syncedVersion` it had.
- **Stamp after the write.** Once the main file is written (or found up to date), a second transaction sets `syncedVersion = version` for the remaining records whose `version` is still the one merged. A record changed on the device meanwhile keeps its change unsynced, as before.
- A file that reads back differently (step 7) was written all the same: its records are stamped, and the fingerprint is forgotten so the next run is a full one, as before.
- A run that stops before the write (folder lost, a write fails, an unexpected error, SY-32) leaves those records unsynced. The next run cannot take the shortcut, because `unsyncedCount` is not 0, and writes them (SY-30).

## Alternatives
- **Only forget the remembered file on every early return:** ends the shortcut, but the record still counts as synced, so the version number can be taken twice and SY-17 can fail. Rejected.
- **Save everything only after the write:** the file would then be written before the local database holds the merge; a failed save after a written file would leave the device behind its own file. Rejected.

## Consequences
- Between the two transactions the records that this device changed count as unsynced, as they did before the run; the trigger of SY-04 sees no new change because step 4 does not write them again.
- Tests: a failed write leaves the change unsynced, and the next run writes it although the file did not change.
