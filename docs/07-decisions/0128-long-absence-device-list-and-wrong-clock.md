# 0128 – A Device Back After Long Absence, the Device List and a Wrong Clock

Date: 2026-12-17. Status: accepted. Refines the tombstone cleanup of [ADR 0003](0003-merge-by-version-counter.md) and the [sync format](../04-architecture/sync-format.md#tombstone-cleanup).

## Context
Three edge cases of the review of 2026-12-17 ([#302](https://github.com/oswin02/HiveDirector/issues/302)):
- A device that was away for more than 180 days still holds records whose tombstones were removed meanwhile. The merge takes a record that exists on one side only "as it is" (rule 3), so the device brought every deletion of that time back.
- The list `devices` in the file only grew.
- A device whose clock lies far in the past dated its deletions before the cutoff of the cleanup, so they were removed at once and the deletion was undone.

## Decision
- **Long absence (SY-35).** When this device's `lastSyncAt` in the file is older than the tombstone lifetime (180 days), a local record that is missing from every file read and whose `version` equals its `syncedVersion` was deleted elsewhere and its tombstone cleaned up: it is removed locally. A record changed since (`version` above `syncedVersion`, or never synced) is kept and written. In such a run all year files are read, and the rule is not applied while a year file is missing (SY-23), because its records are missing for another reason.
- **Device list (SY-38).** Entries whose `lastSyncAt` is older than twice the tombstone lifetime (360 days) are left out when the file is written. A device away that long is no longer listed; it is treated like a device on its first sync and its deletions of that time come back. That case is accepted.
- **Wrong clock (SY-36).** Before the merge, a local deletion that is not synced yet and whose `deletedAt` is older than the cutoff gets the time of the sync as `deletedAt` and `updatedAt` and a version one higher. When the phone's time is more than a day before the latest `lastSyncAt` in the file, the sync notice "the date of this phone seems wrong" is shown. The sync still runs.

## Alternatives
- **Keep the tombstones for ever:** the file grows without limit ([ADR 0090](0090-sync-file-per-year-and-conflict-copies.md)). Rejected.
- **Refuse to sync after a long absence:** the device's own changes would never arrive. Rejected.
- **Stop the sync on a wrong clock:** the device's changes would wait until the user fixes the clock; the notice is enough because the stamps are corrected. Rejected.

## Consequences
- Tests: a device back after 200 days removes a record deleted and cleaned up meanwhile, and keeps one it changed; an entry of 400 days is left out of the list; a deletion dated before the cutoff survives the sync; a clock behind the file gives the notice.
