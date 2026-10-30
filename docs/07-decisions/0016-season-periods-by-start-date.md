# 0016 – Season Periods Defined by Start Dates

Date: 2026-10-30. Status: accepted.

## Context
Colonies without their own `inspectionIntervalDays` use the season default for today's date (RM-03), e.g. 7 days from April to July and 14 days otherwise. The periods and days must be editable in the settings. The documents did not say how a season is defined, so the settings could contain gaps or overlaps.

## Decision
The season default intervals are a list of periods. Each period has a start day (day and month) and an interval in days. A period applies from its start day until the day before the next start day; the last one runs over the year end until the first start day.

- At least one period, at most twelve. Start days are different from each other. 29 February is not allowed as a start day, so every period exists in every year.
- Interval days 1–60, the same range as `inspectionIntervalDays` (HM-22).
- Defaults: from 1 April 7 days, from 1 August 14 days.

## Alternatives
- **One main season (from/to + days) and one interval for the rest of the year:** closest to the wording of the example and the simplest settings screen, but fixed to two seasons. Rejected.
- **Periods with start and end day:** allows gaps and overlaps, which then need rules and error messages. Rejected.
- **One interval per calendar month:** no gaps, but twelve fields to edit, and season changes only at month boundaries. Rejected.

## Consequences
- Gaps and overlaps cannot occur, so every date has exactly one season default.
- More than two seasons need no change to the model.
- The settings screen (M5) edits a list of start days with intervals.
