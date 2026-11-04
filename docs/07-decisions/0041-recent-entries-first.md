# 0041 – Screens Show the Recent Entries, the Rest Is One Tap Away

Date: 2026-11-04. Status: accepted.

## Context
The colony detail showed every inspection, treatment, harvest batch and placement, the hive detail every placement and stay. With weekly inspections a colony gains 20 to 30 entries per season, and after a few years the open tasks and the harvest sat far down the screen. The Due tab listed every task ever marked done (RM-21), and a task for a whole apiary creates one task per colony (WA-10), so one task for 30 colonies added 30 rows to the open and later to the done list.

## Decision
- The colony detail shows the open tasks first, then the latest three inspections, the treatments running or started this calendar year, the harvest of this and last year and the latest three placements (HM-41). "Show all" opens a colony history with all of these in one list, newest first, grouped by year (HM-42).
- The hive detail shows the latest three placements and stays; "Show all" shows the rest in place (HM-43). These lists grow by a few entries a year, so they need no screen of their own.
- The Due tab shows the tasks done in the last 14 days; "Show all done" opens the full list (WA-16).
- Tasks created together for several colonies of one apiary are one row, open and done, like the inspections due at one apiary (LO-09). They are recognised by equal title, due date, person, state and apiary (WA-17), so the data model does not change.

## Alternatives
- **Collapsible sections:** no new screen, but an opened section is as long as before. Rejected.
- **Only the current season on the detail, older years further down on the same screen:** keeps one screen, but early in the year the detail is nearly empty and the screen still grows over the years. Rejected.
- **Done tasks collapsed with their count, or only the last ten:** the collapsed section is endless once opened; ten done tasks are used up by one task for an apiary. Rejected.
- **A group ID stored on tasks created together:** recognises a group exactly, but needs a new field, a migration and a sync format change for little gain. Rejected; two tasks that only happen to match are shown together, which does no harm.

## Consequences
- The colony detail keeps the same length after years of records.
- One more screen per colony, the colony history, and one for the done tasks.
- Tasks with the same title and due date for colonies of one apiary are grouped even if they were created one by one.
