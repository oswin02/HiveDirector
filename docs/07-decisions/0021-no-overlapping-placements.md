# 0021 – Placements of a Hive or a Colony Do Not Overlap

Date: 2026-10-31. Status: accepted. Answers [#50](https://github.com/oswin02/HiveDirector/issues/50).

## Context
A placement may start in the past, e.g. when a move is recorded a few days later. The repository only checked the state of today: the target hive has no open placement (HM-31) and the colony has no other open placement (HM-32). A colony could therefore be placed in a hive for a period in which that hive already held another colony, or while the colony itself still stood in another hive.

Several rules rely on a unique answer to "which colony lived in this hive on this day" and "which hive did this colony live in on this day": the hive of an inspection is taken from the placement on the inspection date ([0008](0008-inspection-hive-by-date.md), IN-06), labels and scans resolve a hive to its colony (QR-22), and the placement history of hives and colonies (HM-33, HM-34) is read as a timeline.

## Decision
Two placements of the same hive, or of the same colony, must not overlap. They may share exactly one day: the day the earlier one ends is the day the later one starts (a move day, on which the new placement applies, see [0008](0008-inspection-hive-by-date.md)). A placement that would overlap is rejected with a message (HM-38). The check runs for every local write that opens a placement: creating a colony in a hive (HM-21), placing it and moving it (HM-30).

## Alternatives
- **Allow overlaps and only check today:** least effort, but the hive of a colony on a date becomes ambiguous. An inspection recorded for such a day could land on the wrong hive, and the history would show two colonies in one box at the same time, which is physically impossible. Rejected.
- **Allow overlaps and shorten the older placement automatically:** no rejection, but it silently rewrites history the beekeeper entered earlier, and it would also have to move inspections between hives. Rejected.

## Consequences
- The placement history of a hive and of a colony is a clean timeline, and "hive on a date" (IN-06) has exactly one answer for local data.
- Recording a move in the past can be rejected; the message says that the hive or the colony was elsewhere in that period.
- Sync can still bring overlapping placements from two devices. How they are shown is decided together with the sync notices in M8 (see [open questions](../08-delivery/open-questions.md#mvp)).
