# 0056 – All Hive Types Editable Through Synced Settings

Date: 2026-11-06. Status: accepted (proposed to the owner on 2026-11-06, to be confirmed with the specification). Amends [ADR 0042](0042-hive-types-as-codes-and-own-records.md).

## Context
The estimate of a honey removal needs the weight of a full honey comb per hive type, and some types allow no removal at all (HV-18, HV-20). The owner asked on 2026-11-06 to make all hive types editable. Until now only the own types are records; the predefined ones are codes with names from string resources and fixed colours (ADR 0042, HT-10).

## Decision
- Every predefined type can be edited in the settings: its name, its label colour, whether honey can be removed, and the weight of a full honey comb (HT-11).
- The changes of a predefined type are a synced record **HiveTypeSetting**, one per type code, made on the first edit. Its id is derived from the code (a name-based UUID), so two phones that edit the same type write the same record and the sync merges them like any record. Fields left empty mean the default of the code: the name from the app's language, the fixed colour, removal allowed except for nucleus box and mating nuc, no weight.
- The hive keeps pointing at the type by `type` (code) or `ownTypeId`; nothing in the hives changes. Own types get the two new fields `removalAllowed` and `combWeightGrams`.
- Predefined types cannot be deleted; their code stays valid in labels (QR-38). "Reset" removes the changes of a predefined type.

## Alternatives
- **Predefined types become own records (a migration of all hives):** one kind of type, but every hive changes and codes in printed labels need a mapping. Rejected.
- **Weights as device settings:** simple, but the phones of one operation would estimate differently. Rejected; the estimate is saved with the removal either way.

## Consequences
- New table and sync record `hiveTypeSettings`, in the same database version and sync format step as ADR 0055.
- The settings list shows all types; the label colour and name of a type come from its setting when there is one (QR-37, HT-07).
