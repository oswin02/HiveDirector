# 0063 – Scan Hives to the Target Apiary

Date: 2026-11-07. Status: accepted, partly replaced by [0080](0080-move-and-set-up-hives-at-once-when-scanned.md) (hives move at the scan, no migration form at the end). Extends WA-08 and WA-12.

## Context
A beekeeper who sets up a new apiary, e.g. at a crop, brings hives from several apiaries. Migration (WA-12) moves a whole apiary or the colonies selected at one apiary, and selecting by scan (WA-08) accepts only hives of the apiary it was started at. To fill one new apiary from three old ones, the beekeeper had to select and migrate three times, once at each source apiary.

## Decision
- The menu of the target apiary offers "Move hives here by scan" (WA-20). The scanner accepts hives of every other apiary and collects them; "Done" opens the migration (WA-12) of the collected hives with this apiary chosen and the date of today. Saving the migration is the only step that changes data.
- A hive without a colony is moved too: a migration moves hives, and the colonies come along.
- The scan mode changes nothing by itself, so leaving it early loses nothing.

## Alternatives
- **Allow other apiaries in "Select by scan":** the selection is kept per apiary and feeds actions for colonies (treat, task, template); mixing apiaries there would change those actions. Rejected.
- **Scan in the list of all colonies:** the list has no target apiary, so the target would be asked afterwards; the menu of the target apiary is the shorter way. Rejected for now.
- **Move each hive at once when scanned:** one step less, but a wrong scan moves a hive without a chance to check the date or the count. Rejected.

## Consequences
- The migration screen can start with a target; the migration logic stays as it is.
- The scanner collects hive ids and hands them to the migration through the app's navigation, because the features do not depend on each other (ADR 0018).
