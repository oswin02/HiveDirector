# 0034 – A Colony Is Known by Its Hive

Date: 2026-11-02. Status: accepted. Changes HM-20.

## Context
A colony needed a name. Hobby beekeepers name their colonies ("Linde"), but a professional operation with a thousand colonies knows them by the number of the hive they live in ([large operations](../02-features/large-operations.md)).

## Decision
The name of a colony is optional (LO-08). Its display name is its name; without a name, the number of its current hive; without both, "Colony without name". Everything that shows a colony uses the display name. Colonies are sorted naturally by their hive's number within an apiary (LO-07).

## Alternatives
- **Generate names, e.g. "Colony 734":** a name that means nothing and does not change when the colony moves. Rejected.
- **Drop the colony and keep only hives:** simpler for some, but loses what a colony is: it moves between hives, has a queen, a history and a harvest. Rejected.

## Consequences
- The display name of an unnamed colony changes when it moves to another hive; its history stays with the colony.
- Lists, pickers, notices and labels use the display name.
