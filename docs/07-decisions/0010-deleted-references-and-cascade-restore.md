# 0010 – Hard and Soft References, Cascade Restore

Date: 2026-10-29. Status: accepted.

## Context
The documents said that a live record whose parent is deleted stays hidden, without saying which reference is the parent. Applied to every reference, this would hide harvest entries of a deleted colony (against HV-09) and hives whose apiary was deleted on another device (against HM-03). It was also open what happens to a hive's history when the hive is deleted, and what happens to a colony's inspections and treatments when the colony's deletion is cancelled by a later change during sync. Without a rule, only the colony would come back, without its history.

## Decision
- Every reference is **hard** or **soft** (table in the [data model](../03-domain/data-model.md#references)). Hard references cascade on deletion and define the parent. Soft references stay and are shown as "deleted hive", "deleted colony" or "no apiary".
- A hive without an open placement can be deleted. Its closed placements and the inspections that reference it stay (HM-18).
- A cascade deletion gives the parent and its children the same `deletedAt`. When the parent's deletion is cancelled during sync, children with that same `deletedAt` come back with a raised version ([sync format](../04-architecture/sync-format.md#cascade-restore), SY-18).

## Alternatives
- **Restore only the parent:** simpler merge, but the colony comes back without its history, and the user cannot get it back. Rejected.
- **Allow deleting a hive only without any placement history:** keeps all references valid, but a hive with history could never be removed, only retired. Rejected.
- **Hide records with any deleted reference:** one rule for everything, but contradicts HV-09 and HM-03. Rejected.

## Consequences
- The merge gets a second pass after the per-record merge. It stays a pure, symmetric and idempotent function, covered by JVM unit tests.
- Restoring needs a live copy of the child on at least one side, because tombstones keep no content.
- The UI needs a "deleted …" display for soft references.
