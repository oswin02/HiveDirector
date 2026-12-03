# 0112 – A Rearing Series Plans With Ordinary Tasks; a Mating Nuc Is No Colony

Date: 2026-12-03. Status: accepted (confirmed by the owner on 2026-12-03). Applies to milestone M43 ([queen rearing](../02-features/queen-rearing.md)).

## Context
Rearing queens is a chain of dates counted from the day of grafting, with preparations before it. The beekeeper moves the day, changes single steps and works with many mating nucs at once. The app already has tasks with the due overview, the calendar and the daily notification, and the hive type mating nuc with its labels.

## Decision
- `RearingSeries` is a synced record of its own with the day of grafting, the breeder queen, starter, finisher and the counts.
- Its steps become ordinary tasks, saved with the series, that carry a reference to the series and the code of their step. Moving the day of grafting moves the open ones.
- There is no setting with the rearing days: each series keeps its steps with their days, and a new series takes those of the series saved last. They are not read back from the tasks, since a step in the past gets no task and tasks can be changed or deleted.
- A mating nuc is a child record of the series (`RearingCell`) that points to a hive of the type mating nuc or carries a free number. It is no colony and the hive gets no placement.
- A queen made from a series refers to it and gets the breeder queen as her mother.

## Alternatives
- **Dates calculated from the series, not stored** (like inspection due dates): nothing to keep in step, but a step could not be ticked off, moved or given to a person without a second record, and calendar, overview and notification would need a new kind of entry. Rejected.
- **Tasks without a reference to the series** (like the follow-up tasks of colony formation, CF-14): simple, but moving the day of grafting would mean changing every task by hand. Rejected.
- **A mating nuc as a colony** formed with a queen cell (CF-06): one history for the queen, but twenty nucs flood the colony list and the inspections due, and each has to be formed one by one. Rejected; a nuc that grows into a colony is formed then.
- **A configurable table of days in the settings:** a second place to keep and sync for what the last series already keeps. Rejected.

## Consequences
- Rearing reminders work with what exists; a task changed on two devices merges like any task.
- Moving the day of grafting changes several records at once.
- A hive used as a mating nuc still counts as empty for placements; the app says so where an empty hive is chosen but does not block it (RS-33, decided by the owner).
- A colony formed with a queen cell can name the series, so its queen gets the mother (RS-32).
