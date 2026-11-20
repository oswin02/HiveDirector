# Feature – Inspections

As of: 2026-11-20. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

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
| IN-14 | *Added 2026-11-20:* As on a hive card, an inspection records the combs given (+) and taken (−): the section "Given + / taken −" has the rows "Combs" (drawn or empty combs), "Foundation", "Brood combs" and "Food combs", each a number from −30 to +30 with "−" and "+" next to it, starting at 0. A row at 0 is stored as empty. The section is folded while every row is at 0 and opens with a tap; an inspection with a value opens it unfolded. |
| IN-15 | *Added 2026-11-20:* The inspection history shows the rows other than 0 in the order of the form, each with its sign and short name (German W, MW, BW, FW), e.g. "+2 MW · −1 BW". |

## Out of Scope
- Photos (see [open questions](../08-delivery/open-questions.md))
- Quick presets such as "all normal"
- Voice input
- Per-frame records; IN-14 counts combs per kind, not single combs
- The colony a comb went to or came from, and booking foundation from the stock (see [open questions](../08-delivery/open-questions.md))
