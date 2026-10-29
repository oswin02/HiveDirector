# 0008 – Inspection Hive Determined by the Inspection Date

Date: 2026-10-29. Status: accepted.

## Context
An inspection stores the hive the colony lived in (`hiveId`), so the history still shows the right hive after the colony moves. Inspections are often recorded later, e.g. in the evening or days after a move. Copying the colony's current hive at save time then stores the wrong hive.

## Decision
`hiveId` is the hive of the colony's placement on the inspection date. It is determined when the inspection is saved and again when its date changes. If the colony had no placement on that date, `hiveId` stays empty. Later moves do not change existing inspections. Criterion: IN-06.

## Alternatives
- **Current hive at save time:** simpler, but wrong for inspections recorded after a move. Rejected.
- **No stored hive, always derived from placements:** always consistent, but the history would change if placements are edited or arrive later through sync. Rejected.

## Consequences
- Saving an inspection needs a lookup of the placement valid on a date. On a move day the new placement applies, because the old one ends and the new one starts on the same date.
- A placement that arrives later through sync does not change inspections already saved.
