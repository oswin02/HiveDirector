# 0084 – Combs and Boxes as a Record of the Colony

Date: 2026-11-21. Status: accepted. Replaces the combs of the inspection (IN-14, IN-15) added on 2026-11-20.

## Context
Since 0.30.2 the inspection had a folded section "Given + / taken −" for combs, foundation, brood and food combs. The owner did not find it, and combs are often given or taken at visits that are no inspection: a honey super goes on, foundation is added, a drone frame is cut. The owner asked for the field on the colony detail, for the number of honey supers and for the drone frame.

## Decision
- "Combs and boxes" is a record of the colony of its own (`CombChange`), recorded with a button among the actions of the colony detail: date, the six rows combs, foundation, brood combs, food combs, drone frames and honey supers (+ given, − taken), "Drone brood cut", person and notes.
- It is no inspection: it does not move the next inspection due and does not show as an inspection.
- The colony detail shows the honey supers and drone frames in the colony as the sum of all records; nothing else stores a count.
- Hanging in a drone frame or cutting drone brood offers a task "Cut drone brood" in 7 days, created with the record.
- The comb fields leave the inspection and its templates (database version 23, sync format 22). The values of existing inspections become records with an id derived from the inspection's id, so the database migration and the upgrade of a sync file make the same record on every device and nothing is doubled. Values in templates are dropped.

## Alternatives
- **Keep the section in the inspection and open it by default:** the owner wanted it outside the inspection. Rejected.
- **Save it as an inspection with only combs:** no new record kind, but a super put on would count as an inspection and move the next inspection due. Rejected.
- **A stored number of supers per colony or hive:** simpler to show, but it would drift from what was recorded and needs a sync rule of its own. Rejected for the sum of the records.
- **The steppers directly on the colony detail, saving at once:** fastest, but a slip of the finger records a change. Rejected (owner, 2026-11-21).

## Consequences
- A new table, a new array in the sync file and a migration that rebuilds the inspection and template tables without the comb columns.
- An inspection or a template that held only combs stays, now without values; the beekeeper can delete it.
- The criteria IN-14 and IN-15 are removed, TP-04 and TP-12 lose the combs, HM-42, HM-44 and HM-45 name the new record.
