# Feature – Inspections

As of: 2026-11-21. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Recording an inspection is an MVP flow with a Compose UI test (see [testing strategy](../06-quality/testing-strategy.md)). Fields: [data model](../03-domain/data-model.md#inspection).

## User Stories
- As a beekeeper at the hive, I scan the QR code and record an inspection for the colony living in it, in a few taps.
- As a beekeeper, I see the inspection history of a colony, newest first.
- As a beekeeper, I note in two taps how many combs, foundation sheets, brood combs and food combs I gave or took, as on my hive card.
- As a beekeeper, I correct or delete an inspection I recorded wrongly.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| IN-01 | An inspection can be saved with only a colony and a date. All other fields are optional. |
| IN-02 | The date defaults to today. A date in the future is rejected. |
| IN-03 | `strength` and `foodStores` accept 1–5 or empty. Empty means "not assessed". |
| IN-04 | `broodFrames` accepts 0–30 or empty. |
| IN-05 | `queenCells` offers `NONE`, `PLAY_CUPS`, `SWARM`, `SUPERSEDURE`, `EMERGENCY` or empty. |
| IN-06 | On save, `hiveId` is set to the hive of the colony's placement on the inspection date, or left empty if there was none. Changing the date determines it again. A later move of the colony does not change existing inspections. If placements overlap after a sync (SY-19), the one with the latest start applies. *Changed 2026-10-29:* previously the current hive at save time ([ADR 0008](../07-decisions/0008-inspection-hive-by-date.md)). |
| IN-07 | Text fields are trimmed. An empty text is stored as `null`. |
| IN-08 | Scanning a hive with an occupied placement leads to a new inspection for its colony in at most one further tap. |
| IN-09 | Scanning a hive without a colony opens the hive and says that no colony lives in it. |
| IN-10 | The colony's inspection history lists inspections newest first, with date and the key values. |
| IN-11 | Editing an inspection increases its `version` and updates `updatedAt` and `updatedBy`. |
| IN-12 | After saving, editing or deleting an inspection, the colony's next inspection due date is recalculated (see [reminders](reminders.md)). |
| IN-13 | *Removed 2026-10-29:* inspections are not restricted to `ACTIVE` colonies; they can be recorded for colonies of any status. |
| IN-14 | *Removed 2026-11-21 ([ADR 0084](../07-decisions/0084-combs-and-boxes-as-a-record-of-the-colony.md)):* the combs given and taken are a record of the colony of their own ([combs and boxes](combs-and-boxes.md), CB-01 to CB-08). From 2026-11-20 the inspection had a section "Given + / taken −" for them. |
| IN-15 | *Removed 2026-11-21 (ADR 0084):* the colony history shows the combs given and taken as records of their own (CB-06). |

## Out of Scope
- Photos (see [open questions](../08-delivery/open-questions.md))
- Quick presets such as "all normal"
- Voice input
- Per-frame records; combs given and taken are counted per kind in [combs and boxes](combs-and-boxes.md)
