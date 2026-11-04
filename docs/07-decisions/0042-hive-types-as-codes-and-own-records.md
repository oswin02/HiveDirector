# 0042 – Predefined Hive Types as Codes, Own Types as Synced Records

Date: 2026-11-04. Status: accepted.

## Context
Every hive gets a type (HT-01, [hive types and labels](../02-features/hive-types-and-labels.md)). Most hives are of a few common kinds: Dadant, Zander, Deutsch Normalmaß, Langstroth, nucleus box, mating nuc. Some operations use their own box size. The type is filtered on (HT-08) and set for hundreds of hives at once (HT-09), so a type must have one spelling across all phones of the operation. The predefined types must appear in the app's language.

## Decision
- The predefined types are an enum `HiveType` with stable codes (`DADANT`, `ZANDER`, `DEUTSCH_NORMALMASS`, `LANGSTROTH`, `NUCLEUS_BOX`, `MATING_NUC`), stored on the hive as `type`. Their names come from string resources.
- Own types are a synced record `OwnHiveType` with a name. The hive refers to one by `ownTypeId`, a soft reference.
- A hive has at most one of the two. Both empty means no type.
- An own type in use cannot be deleted on the device (HT-06); one deleted on another device leaves the hive showing "deleted type".

## Alternatives
- **Free text per hive:** simplest, but "Dadant" and "dadant " become two types, the filter becomes unreliable, and the predefined names cannot be translated. Rejected by the owner.
- **All types as synced records, the predefined ones created on first start:** two phones would create "Dadant" twice with different UUIDs, and the names would be stored in the language of the phone that created them. Rejected.
- **All types as records with fixed, well-known UUIDs for the predefined ones:** avoids duplicates, but a predefined record could be renamed or deleted like an own one, and its translated name would not match a stored name. Rejected.
- **Own types as a device-local list in the settings:** not shared by the operation, so another phone shows a hive's type as unknown. Rejected.

## Consequences
- The hive gains two nullable fields; a new record kind `ownHiveTypes` goes into the sync file (format 4) and the database.
- New predefined types can be added as new codes; codes are never renamed (data model, value conventions).
- Converting an own type into a predefined one, or back, is a change of each hive, e.g. with HT-09.
