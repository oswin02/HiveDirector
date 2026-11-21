# 0085 – Winter Rest as a Season Without Inspections

Date: 2026-11-21. Status: accepted. Extends [0016](0016-season-periods-by-start-date.md).

## Context
The next inspection is due at the latest inspection plus an interval, 14 days outside the main season by default. In winter the colonies are not opened, so the app reported inspections due every two weeks from November to February and sent notifications for them. The owner asked for the winter to be handled better and chose a winter rest without inspections.

## Decision
- A season period (ADR 0016) has either an interval or is a **winter rest**. The settings show a switch "Winter rest" per period instead of the days.
- A due date that falls into a winter rest moves to its last day, the day before the next period with an interval starts. So the first inspection after the winter is due at its end, for colonies with and without their own interval. No inspection is due and nothing is notified during the rest.
- While today lies in a winter rest, a colony without its own interval counts with the interval of the first period after the rest.
- At least one period has an interval.
- The default becomes: from 1 March 14 days, from 1 April 7 days, from 1 August 14 days, from 1 November winter rest. A device that saved its own periods keeps them and adds the winter rest in the settings.
- The stored text marks a rest as `rest`, e.g. `11-01:rest`.

## Alternatives
- **A winter check once a month instead of nothing:** useful, but needs a record kind of its own; may follow later.
- **A long winter interval:** possible today, but the due date then falls on a random day in winter, depending on the last autumn inspection. Rejected.
- **A separate start and end date for the winter rest:** a second way to describe periods next to the seasons; the season periods already describe parts of the year. Rejected.

## Consequences
- The due overview, the colony list and the daily notification follow without change, since they all use the calculated due date.
- Existing devices with their own periods see no change until they add a winter rest; the manual says how.
