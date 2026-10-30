# 0017 – No SQL Foreign Keys in the Local Database

Date: 2026-10-30. Status: accepted.

## Context
Records reference each other (colony → placements, batch → entries, hive → apiary, …). SQLite can enforce these references with foreign keys and delete children with `ON DELETE CASCADE`. In HiveDirector, deleting a record does not remove its row: it becomes a tombstone ([ADR 0010](0010-deleted-references-and-cascade-restore.md)). Soft references deliberately point to deleted hives, colonies and apiaries. During sync, records arrive in any order, and a live child of a deleted parent can arise and must be kept.

## Decision
The Room database declares no foreign keys. Every reference column has an index for fast lookups. The rules for references (cascades with the same `deletedAt`, clearing `apiaryId`, refusing to delete an occupied hive) are implemented in the repositories, inside one transaction, and tested with an in-memory database.

## Alternatives
- **Foreign keys with `ON DELETE CASCADE`:** would delete children physically, so tombstones and the cascade restore during sync would be lost. Rejected.
- **Foreign keys without actions (`NO ACTION`):** would reject a child whose parent is not there yet during sync, and a tombstone removed after 180 days would block on its children. Rejected.
- **Foreign keys for hard references only, deferred:** still fails when a tombstone is removed while a live child from sync remains. Rejected.

## Consequences
- The database cannot catch a wrong reference by itself; repository tests have to cover every reference rule.
- Sync can write records in any order.
- Removing old tombstones needs no special order.
