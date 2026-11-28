# 0101 – Daily Means on the Device and a Cache of Three Years

Date: 2026-11-28. Status: accepted.

## Context
The Open Data Hub gives measurements of 10 minutes for recent days ([ADR 0100](0100-weather-data-from-the-open-data-hub-in-steps.md)). The sum needs one daily mean per day. The cache must survive the year end for the comparison with earlier years, without growing, and it must not enter the sync.

## Decision
- The app calculates the daily mean itself: the mean of all measurements of the day in the time zone Europe/Rome, only for days with at least 75 % of the expected measurements (GD-04). Days below that have no daily mean and are counted as "days without data" instead of being guessed (GD-02, GD-17).
- Only the daily means are kept, not the measurements: at most 366 numbers per station and year.
- The cache holds the current year and the two before; older years are deleted on the first opening of a new year. A complete year is never fetched again (GD-14, GD-15).
- The cache is a file in the app's no-backup folder, like the error log, not a table of the database: it is rebuilt from the internet, never synced and never restored from a backup (GD-16). The chosen stations are a setting.
- The calculation is a pure function in `:core:model` (GD-01 to GD-05).

## Alternatives
- **(Minimum + maximum) / 2 as the daily mean:** what the Eurac data use, and cheaper, but it differs from the mean of all measurements by a few tenths of a degree and from what weather services publish as the daily mean. Rejected; if the province's own definition is found to differ, the rule changes with a spec change (open question).
- **Estimating missing days from their neighbours:** a smoother sum, but it invents values in a figure the beekeeper may read as measured. Rejected; the days without data are shown.
- **A Room table for the cache:** typed queries, but every table must be handled by the sync and the backup, and this one must not. Rejected.
- **Keeping all years:** a longer comparison, but the cache grows and an old year is rarely looked at. Rejected; three years is the limit.

## Consequences
- A fetch is repeated after a new phone or a cleared cache; the beekeeper sees the progress (GD-10).
- The sum can differ by a small amount from sums published by the province or other services.
- No change to the database, the sync format or the migrations.
