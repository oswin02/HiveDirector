# Feature – Honey Harvest

As of: 2026-11-01. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Fields: [data model](../03-domain/data-model.md#harvestbatch).

## User Stories
- As a beekeeper, I record an extraction run as a batch with a batch code, so I can print the code on the jars.
- As a beekeeper, I record how much honey came from each colony, or only the total of the extractor if I did not weigh per colony.
- As a beekeeper, I see the total of a batch and the harvest per colony.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| HV-01 | A batch is created with a code and an extraction date. Extractor name, honey type and notes are optional. |
| HV-02 | A batch code already used by another live (not deleted) batch on the device, ignoring case, is rejected with a message. |
| HV-03 | An entry is added to a batch with an amount and, optionally, a colony. Without a colony, the amount counts for the whole extractor. |
| HV-04 | The amount is entered in kg with up to three decimals and stored as whole grams. It must be greater than 0. |
| HV-05 | A batch can mix entries with and without a colony. |
| HV-06 | The batch total is the sum of its entries and is shown in kg. It is calculated, not stored. |
| HV-07 | The colony view shows the harvest of that colony per batch and per year. |
| HV-08 | Deleting a batch also deletes its entries. |
| HV-09 | Entries of a deleted colony stay in the batch, are shown as "deleted colony", and count towards the total. |
| HV-10 | *Removed 2026-10-29:* no warning when harvesting from a colony within its withdrawal period. |
| HV-11 | The extraction date of a batch is not in the future. |

After an extraction, the amounts of many colonies are entered one after another: the entry form opens as a dialog on the batch and offers "save and next", which keeps the dialog open for the next colony.

For HV-04, both a comma and a point are accepted as decimal separator (`12,5` and `12.5`), whatever the app language. Thousands separators are not accepted.

## Out of Scope
- Jar labels with batch code
- Stock management of jars and sales
