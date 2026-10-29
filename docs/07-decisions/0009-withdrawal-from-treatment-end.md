# 0009 – Withdrawal Period Counted From the End of the Treatment

Date: 2026-10-29. Status: accepted.

## Context
A treatment had only a start date, and the withdrawal period was counted from it. Many varroa treatments last several days or weeks (e.g. formic acid), and product labels usually count the withdrawal period from the end of the treatment. Counting from the start would end the period too early.

## Decision
A treatment gets an optional `endDate`, not before its start `date`, which may lie in the future. The end of the withdrawal period is `endDate` + `withdrawalDays`, or `date` + `withdrawalDays` if `endDate` is empty. The app still never suggests withdrawal days. Criteria: RM-10, RM-12, RM-15.

## Alternatives
- **Always count from the start date:** simpler, but the user would have to add the treatment duration to the withdrawal days by hand, against the label. Rejected.
- **Required end date:** exact, but a burden for single-day treatments such as oxalic acid dribbling. Rejected.

## Consequences
- One more optional field in the data model and the sync format (`formatVersion` 1 still, as nothing is released yet).
- Changing the end date reschedules the withdrawal notification (RM-12).
