# 0003 – Record-Level Merge by Version Counter

Date: 2026-10-19. Status: accepted. Revised 2026-10-29: usage assumption changed from one person to an operation with several people; a notice for overwritten concurrent edits was added. The merge rule itself is unchanged.

## Context
The app is designed for a beekeeping operation with several people and several devices sharing one sync file. Devices change data offline and later meet in the same sync file. Even so, people usually work on different colonies, apiaries or tasks, so two devices editing the same record between two syncs is expected to be rare. The merge must give the same result on every device, must not need a server, and must be simple enough to test fully.

## Decision
Every record carries a UUID, a version counter, a UTC modification timestamp, the device ID of the last writer and an optional deletion timestamp. Records are merged as a whole:

1. Higher version wins; then the later timestamp; then the device ID.
2. Deletion against modification is decided by time; the user gets a notice.
3. Deleted records stay as tombstones for 180 days.

The full algorithm is in the [sync format](../04-architecture/sync-format.md#merge).

## Alternatives
- **Last write wins by timestamp only:** simpler, but wrong device clocks can override a record that was edited more often. Rejected.
- **Field-level merge:** fewer lost edits, but much more complex and can produce combinations nobody entered. Rejected.
- **CRDTs:** robust, but heavy for this data and hard to keep readable in JSON. Rejected.

## Consequences
- When two devices edit the same record between two syncs, one edit is lost. The user gets a "change overwritten" notice, so the loss is never silent. This is acceptable because such concurrent edits are expected to be rare, even with several people and devices. If they turn out to be frequent in practice, this decision must be revisited (e.g. field-level merge or a conflict notice).
- Values derived from several records (due dates, totals, current hive) are calculated, never stored, so they cannot conflict.
- Invariants across records (one open placement per colony) can be broken by a merge; the app detects this and asks the user.
