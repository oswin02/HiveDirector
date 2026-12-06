# 0119 – Database Files in `:core:data` Are Split by Subject Area

Date: 2026-12-06. Status: accepted.

## Context
The repository check of 2026-12-04 ([#277](https://github.com/oswin02/HiveDirector/issues/277)) found that `Entities.kt` (756 lines), `Migrations.kt`, `SyncDao.kt` and `Mappers.kt` in `:core:data` grow with every feature. The sync codecs in `:core:model` are already split by subject area (apiary, care, breeding, rearing, work, harvest, business).

## Decision
- **No file under `core/data/src/main` is longer than 400 lines.** `tools/file-size-check.py` lists violations; the CI runs it in the `test` job, and its tool test also runs it against the repository.
- Entities and mappers are split into one file per subject area, in the package they already have (`…core.data.db`), so no import changes. Helpers that all areas use stay in one support file.
- `SyncDao` is split into one interface per subject area; `SyncDao` extends them and stays the only `@Dao` that the database exposes, so no caller changes.
- Migrations are split by version range into several files; `SCHEMA_MIGRATIONS` stays in `Migrations.kt`. No migration, schema file or table changes, and every migration keeps its test against the old schema version.

## Alternatives
- **Split without a check:** the files would grow again, as the codecs would if nobody watched them.
- **Own Gradle modules per area:** more build files and module rules for no gain; the module rules hold ([ADR 0036](0036-business-area-is-premium.md)).
- **Several `@Dao` interfaces for sync:** would also touch `RoomSyncStore` and its tests; inheritance keeps every call the same.

## Consequences
- A new feature adds its entity, mapper and sync queries to the file of its area, or starts a new one.
- The limit of 400 lines may need to change; that is a change of this record.
