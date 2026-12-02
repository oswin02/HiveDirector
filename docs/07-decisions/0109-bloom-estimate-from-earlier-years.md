# 0109 – Estimate When a Guide Value Is Reached from Earlier Years

Date: 2026-12-01. Status: accepted.

## Context
The card of a station says how much of the sum is to go until the next guide value for a bloom ([growing degree sum](../02-features/growing-degree-sum.md), [ADR 0102](0102-guide-values-for-blooms-from-an-unofficial-list.md)). The beekeeper wants a date, not a number of degree days, because the sum grows fast or slowly with the weather. A weather forecast would need a second data source and a connection ([ADR 0100](0100-weather-data-from-the-open-data-hub-in-steps.md)). The earlier years at the station are on the device already when the beekeeper has compared with last year (GD-14, GD-15). The owner agreed on 2026-12-01 on how to use them.

## Decision
- For each earlier year on the device: find the first day on which its sum was as high as today's sum (tie), and count the days from there to the day that year reached the guide value. That is n days from the last complete day of this year.
- Combine all earlier years on the device with the **mean** of the n values and round it to whole days. The estimate is the last complete day plus that mean, at the earliest tomorrow. When the years lie apart, the earliest and the latest date are shown as a range.
- A year counts only when it reached the guide value and the tie occurs in it. Without such a year there is no estimate and the card shows "<n> to go" as before.
- Nothing is fetched for the estimate: it uses what the device holds (GD-15), earlier years only after "Compare with last year" (GD-14).
- The function is pure and lives in `:core:model` next to the guide values (GD-22).
- The estimate is always marked as approximate ("ca.").

## Alternatives
- **Median instead of the mean:** robust against one odd year, but with at most two earlier years on the device (GD-15) the median of two values is their mean anyway, and with one year it is that value. The mean uses every year with the same weight and is simple to explain. Chosen: the mean; the range shows an odd year.
- **Weather forecast of the Open Data Hub:** more exact in the next days, but a second data source, more requests, and nothing for the weeks ahead. Rejected.
- **Average temperature of earlier years from today on:** needs the daily course of all years and says less than the tie method, which already contains how fast a year rose at this point. Rejected.
- **Load more years for a better estimate:** more requests on the Hub that the beekeeper did not ask for (GD-14). Rejected.

## Consequences
- With one earlier year the estimate is that year's pace; the range appears only with two years that differ.
- A very warm or cold spring ahead moves the real date away from the estimate; "ca." and the range say so.
- Without a comparison with last year there is no estimate, and the card stays as before.
- The spec's "nothing is predicted" and the non-goal of a predicted date fall away; GD-23 and GD-17 change, GD-24 to GD-28 are new.
