# 0037 – History of Apiaries per Hive

Date: 2026-11-02. Status: accepted. Changes the data model: `Hive.apiaryId` is replaced by stays.

## Context
A hive stored only its current apiary. Migratory beekeepers move whole apiaries or some hives to a crop and back; afterwards nobody could tell at which apiary an inspection, a treatment or a harvest took place, which matters e.g. for single-flower honey and for treatment records ([working at the apiary](../02-features/working-at-the-apiary.md)).

## Decision
A hive has stays (WA-11): records with the hive, the apiary, a start date and, once it left, an end date, like the placements of colonies in hives (HM-30, HM-38). Stays of one hive do not overlap; they may share only the day of the move. The current apiary is the one of the open stay. A migration (WA-12) ends the open stays of all chosen hives and starts new ones at the target, in one transaction. The apiary of an inspection, treatment or harvest entry is calculated from the colony's placement and its hive's stay on that date, not stored (WA-14).

## Alternatives
- **Keep only the current apiary and move many hives at once:** simpler, but loses the history the migration is about. Rejected by the owner.
- **Store the apiary on every inspection, treatment and entry:** quick to read, but has to be kept right when a stay is corrected, and duplicates what the stays already say. Rejected.

## Consequences
- New synced record `HiveStay`; `Hive.apiaryId` is removed. Sync checks gain overlapping or double open stays, like placements (SY-10, SY-19).
- Deleting an apiary closes the open stays of its hives (HM-03).
