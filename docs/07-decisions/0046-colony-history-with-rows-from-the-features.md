# 0046 – The Colony History Takes Its Rows From the Features

Date: 2026-11-04. Status: accepted.

## Context
The colony history (HM-42) lists the inspections, treatments, harvest entries and placements of a colony in one list, newest first, grouped by year. These records belong to four feature modules, which never depend on each other ([architecture](../04-architecture/architecture.md)). Until now the colony detail showed the parts of other features as whole sections in slots filled by `:app`. A list ordered by date across all kinds cannot be built from whole sections.

## Decision
- The colony history screen belongs to `:feature:hives`. Its ViewModel reads the records from the repositories in `:core:model`, merges and sorts them and groups them by year.
- The rows of inspections, treatments and harvest entries are slots: `:app` fills them with a row composable of the owning feature, which gets the record and shows its kind, date and key values in that feature's words. The placement rows belong to `:feature:hives`.
- Tapping an inspection or a treatment opens its edit screen through a route that `:app` wires, as on the colony detail.

## Alternatives
- **Each feature delivers ready history entries (text resources and arguments) through a shared interface in `:core:ui`:** the screen would need no slots, but texts with plurals and optional parts become data structures that are hard to read and test. Rejected.
- **The screen in `:app`:** `:app` contains no screens besides the scaffold, and the screen would still need the formatting of three features. Rejected.
- **One section per feature and year:** keeps the existing whole-section slots, but the entries of a year are no longer in date order, which HM-42 asks for. Rejected.

## Consequences
- The key values of an inspection, a treatment or a harvest entry are written once, in their feature, and shown the same on the colony detail and in the history.
- `:feature:hives` reads the inspection, treatment and harvest repositories for sorting and grouping only.
- A new kind of colony record adds a row slot to the history.
