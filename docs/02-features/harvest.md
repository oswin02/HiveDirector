# Feature – Honey Harvest

As of: 2026-11-06. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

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

### Honey Removal at the Colony
*Added 2026-11-06 ([ADR 0055](../07-decisions/0055-honey-removal-at-the-colony-batch-after-the-extraction.md)):* the honey is fetched at an apiary and the removal is written down per colony, like a treatment: from the colony, one colony at a time, or in a scan mode that goes from hive to hive. All combs are extracted together and the honey goes into a container that gets the batch number; one container can hold several extraction runs. So a removal has no batch at first, and its kilograms are an estimate.

| ID | Criterion |
|---|---|
| HV-12 | The colony view has a section "Honey harvest" below the treatments: the button "Record removal" (outlined, LF-15; HV-18), the latest removals of that colony, newest first, with date, combs, the estimated kilograms (HV-17) and the batch code or "not extracted yet", and "Show all" (HV-07). |
| HV-13 | The removal form of a colony has the date (today first, not in the future), the person who removed the honey (WA-02: this device's person, which can be changed) and either the number of full combs (a whole number from 1 to 99), with the counting rule (HV-16), or the amount in kg when the beekeeper weighed it (HV-04). With both, the kg count. Saving adds a removal of that colony with its estimate (HV-17) or its entered amount and returns to the colony. |
| HV-14 | "Scan removals" (at an apiary, in the colony list and under More → Honey harvest) is a mode for the work at the hives: the date is set once (today first, not in the future); the beekeeper scans the label of a hive, enters the combs or the kg (HV-13) and saves, and the scanner is ready for the next hive. The person is set once like the date. A short vibration and a message naming the colony confirm each removal. A hive without a colony, a hive of a type that forbids removals (HV-18), a deleted hive, a label no hive was created for and a code in another format show a notice, and scanning goes on. Hives of every apiary may be scanned. A summary at the end lists the colonies with a removal and the notices; "Undo all" deletes the removals of this run as long as the summary is open, and a removal changed since is kept and named. |
| HV-15 | "Honey harvest" under More stays the overview of the batches with their totals and codes (HV-06), and has the entry "Not extracted yet" with the open removals (HV-21). An entry without a colony, for the whole extractor, is recorded in the batch (HV-03). |
| HV-16 | Only combs of the honey chamber count, and only full ones: combs that are half full are added up, so 6 half-full combs are entered as 3. The form says so. For Dadant it adds that a honey-chamber comb is half the size of a brood-chamber comb, so a full comb from the brood chamber counts as 2. |
| HV-17 | The estimate of a removal is its combs times the weight of a full honey comb of the colony's hive type (HV-20), saved in grams with the removal. A colony without a hive or without a type has no weight, and a type without a weight gives no estimate: the removal is saved with its combs, and the form points to the settings. A later change of a weight changes no saved removal. The estimate is shown as "about … kg", also on the colony; the beekeeper corrects the real amount in the batch. An amount entered in kg (HV-13) is taken as it is, shown without "about", and counts in the batch like an estimate (HV-22). |
| HV-18 | A hive type can allow or forbid removals (HT-11, HT-12). A colony in a hive of a type that forbids them, such as a nucleus box or a mating nuc, has no button "Record removal" and a scan of its hive shows a notice (HV-14). A colony without a hive can record a removal. |
| HV-19 | A removal is edited (date, combs or kg) and deleted from its row on the colony and in the batch, after asking when deleting. Editing the combs recalculates the estimate (HV-17). |
| HV-20 | The weight of a full honey comb is set per hive type in the settings "Hive types" (HT-11): in kilograms, greater than 0, up to two decimals, comma or point (HV-04). There is no preset weight. |
| HV-21 | "Not extracted yet" lists the removals that are in no batch, newest first, grouped by apiary (WA-14, on the date of the removal) with colony, date, combs and estimate. |
| HV-22 | In a batch, "Add removals" lists the open removals (HV-21); the beekeeper selects several and confirms, and they belong to the batch. A removal can be taken out of the batch again. The batch shows its removals and the estimated sum, "about … kg", next to its total (HV-06). |
| HV-25 | The removal and the extraction can be done by different people: a removal has the person who took the honey (HV-13), a batch the person who extracted it (WA-02: this device's person, which can be changed in the batch form). Both are shown next to the date; people are not deleted, only marked inactive (WA-01). |
| HV-23 | While a batch has removals and no entry, "Take over estimate" adds an entry for the whole extractor (HV-03) with the estimated sum, which the beekeeper corrects like any entry. Further extraction runs into the same container are added as further entries. |
| HV-24 | Deleting a batch deletes its entries (HV-08) and frees its removals: they are open again. Removals of a deleted colony stay, are shown as "deleted colony" and count in the estimates, like entries (HV-09). |

The removal needs no batch and no extraction person, no batch code and no honey type: they are given when the combs go into a container (HV-22, HV-01). The batch date is the day the container was started; the entries carry the amounts of the runs.

After an extraction, the amounts of many colonies can still be entered one after another in a batch: the entry form opens as a dialog and offers "save and next".

For HV-04 and HV-20, both a comma and a point are accepted as decimal separator (`12,5` and `12.5`), whatever the app language. Thousands separators are not accepted.

## Changed Criteria
- HV-07: the colony view shows the removals (HV-12) and, per year, the estimated amount of its removals plus the entries recorded for the colony in batches; amounts from removals are marked as estimates.

## Out of Scope
- Jar labels with batch code
- Stock management of jars and sales
