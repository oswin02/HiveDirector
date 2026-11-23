# Feature – Honey Harvest

As of: 2026-11-20. Status: binding. Derived from the requirements and the data model; criteria beyond them were confirmed by the project owner on 2026-10-29.

Fields: [data model](../03-domain/data-model.md#harvestbatch). The quality data of a batch for the Qualitätszeichen Südtirol (analyses, fillings, operation book) is in [honey quality](honey-quality.md).

## User Stories
- As a beekeeper at the apiary, I write down per colony how many full honey combs I took, also by scanning hive after hive, and see an estimate in kg.
- As a beekeeper, I record the extraction runs into a batch with a batch code and a container, so I can print the code on the jars, and correct the estimate with the weighed amount.
- As a beekeeper, I record how much honey came from each colony, or only the total of the extractor if I did not weigh per colony.
- As a beekeeper, I see the total of a batch and the harvest per colony.
- As a beekeeper, I note work on a honey container, such as stirring or bottling, and see it when I scan or open the container.

## Acceptance Criteria
| ID | Criterion |
|---|---|
| HV-01 | A batch is created with a code and a date. Honey type, container (HV-26) and notes are optional. The extractor name is no longer asked; values that exist stay. |
| HV-02 | A batch code already used by another live (not deleted) batch on the device, ignoring case, is rejected with a message. |
| HV-03 | An entry is added to a batch with an amount and, optionally, a colony. Without a colony, the amount counts for the whole extractor. |
| HV-04 | The amount is entered in kg with up to three decimals and stored as whole grams. It must be greater than 0. |
| HV-05 | A batch can mix entries with and without a colony. |
| HV-06 | The batch total is the sum of its extractions (HV-22) and entries (HV-03) and is shown in kg. It is calculated, not stored. |
| HV-07 | The colony view shows the harvest of that colony per batch and per year. |
| HV-08 | Deleting a batch also deletes its entries. |
| HV-09 | Entries of a deleted colony stay in the batch, are shown as "deleted colony", and count towards the total. |
| HV-10 | *Removed 2026-10-29:* no warning when harvesting from a colony within its withdrawal period. |
| HV-11 | The extraction date of a batch is not in the future. |

### Honey Removal at the Colony
*Added 2026-11-06 ([ADR 0055](../07-decisions/0055-honey-removal-at-the-colony-batch-after-the-extraction.md), [ADR 0057](../07-decisions/0057-extractions-and-containers.md)):* the honey is fetched at an apiary and the removal is written down per colony, like a treatment: from the colony, one colony at a time, or in a scan mode that goes from hive to hive. All combs are then extracted together, and the honey goes into a container with a batch code; one batch can hold several extractions. So a removal has no extraction at first, and its kilograms are an estimate. The removal and the extraction can be done by different people.

| ID | Criterion |
|---|---|
| HV-12 | The colony view has a section "Honey harvest" (*changed 2026-11-20:* below the facts, HM-41; the button "Removal" is among the actions, HM-44, HV-18): the latest removals of that colony, newest first, with date, combs, the estimated kilograms (HV-17) and the batch code or "not extracted yet", and "Show all" (HV-07). |
| HV-13 | The removal form of a colony has the date (today first, not in the future), the person who removed the honey (WA-02: this device's person, which can be changed), the honey type (HV-23) and either the number of full combs (a whole number from 1 to 99), with the counting rule (HV-16), or the amount in kg when the beekeeper weighed it (HV-04). The combs field has buttons "+" and "−" that change the number by one within 1 to 99. With both, the kg count. Saving adds a removal of that colony with its estimate (HV-17) or its entered amount and returns to the colony. |
| HV-14 | "Scan removals" (at an apiary, in the colony list and under More → Honey harvest) is a mode for the work at the hives: the date, the person and the honey type are set once (today first, not in the future); the beekeeper scans the label of a hive, enters the combs or the kg (HV-13) and saves, and the scanner is ready for the next hive. A short vibration and tone and a message naming the colony confirm each removal. A hive without a colony, a hive of a type that forbids removals (HV-18), a deleted hive, a label no hive was created for and a code in another format show a notice, and scanning goes on. Hives of every apiary may be scanned. A colony scanned again in the same run, also after other colonies, opens its removal of this run with the values it has, and saving changes that removal; a label that is held in front of the camera without a pause counts once. A summary at the end lists the colonies with a removal and the notices; "Undo all" deletes the removals of this run as long as the summary is open, and a removal changed since, not in this run, is kept and named. |
| HV-15 | "Honey harvest" under More stays the overview of the batches with their totals and codes (HV-06), and has the entries "Not extracted yet" (HV-21) and "Containers" (HV-26). |
| HV-16 | Only combs of the honey chamber count, and only full ones: combs that are half full are added up, so 6 half-full combs are entered as 3. The form says so. It gives no hint on combs of the brood chamber; how to count a comb of another size is up to the beekeeper. |
| HV-17 | The estimate of a removal is its combs times the weight of a full honey comb of the colony's hive type (HV-20), saved in grams with the removal. A colony without a hive or without a type has no weight, and a type without a weight gives no estimate: the removal is saved with its combs, and the form points to the settings. A later change of a weight changes no saved removal. While the combs are typed, the form shows the estimate, and the empty kg field shows it as a suggestion; the beekeeper overrides it by typing the weighed amount (HV-13), the same in the scan mode (HV-14). The estimate is shown as "about … kg", also on the colony; the beekeeper corrects the real amount when recording the extraction (HV-22). An amount entered in kg (HV-13) is taken as it is and shown without "about". |
| HV-18 | A hive type can allow or forbid removals (HT-11, HT-12). A colony in a hive of a type that forbids them, such as a nucleus box or a mating nuc, has no button "Record removal" and a scan of its hive shows a notice (HV-14). A colony without a hive can record a removal. |
| HV-19 | A removal is edited (date, combs or kg, person, honey type) and deleted from its row on the colony and in the extraction, after asking when deleting. Editing the combs recalculates the estimate (HV-17). |
| HV-20 | The weight of a full honey comb is set per hive type in the settings "Hive types" (HT-11): in kilograms, greater than 0, up to two decimals, comma or point (HV-04). There is no preset weight. |
| HV-21 | "Not extracted yet" lists the removals that are in no extraction, newest first, grouped by apiary (WA-14, on the date of the removal) with colony, date, combs or kg, honey type and estimate. |
| HV-22 | In a batch, "Record extraction" asks for the date (today first, not in the future), the person who extracted (WA-02: this device's person, which can be changed), the open removals (HV-21) that were extracted, selected from a list (none is allowed), and the amount in kg (HV-04), preset with the estimated sum of the selected removals and corrected by the beekeeper. Saving adds an extraction to the batch; the selected removals belong to it. An extraction is edited and deleted after asking; deleting it frees its removals. The batch lists its extractions newest first with date, person and amount, and shows the estimated sum of their removals, "about … kg", next to its total (HV-06). |
| HV-23 | A removal has an optional honey type, free text, given at the removal (HV-13); the types used before are offered. A batch has a honey type (HV-01). When an extraction brings removals of a type other than the batch's, the app asks whether the type of the batch is changed to the type of the removals (with several, it offers each; "Keep" is always offered). A batch without a type takes the type of the removals without asking when they all have the same one. |
| HV-24 | Deleting a batch deletes its extractions and entries (HV-08) and frees their removals: they are open again. Removals of a deleted colony stay, are shown as "deleted colony" and count in the estimates, like entries (HV-09). |
| HV-25 | The removal and the extraction have each their person (HV-13, HV-22), shown next to the date; people are not deleted, only marked inactive (WA-01). The batch has no person. |
| HV-26 | The beekeeper creates containers under More → Honey harvest → "Containers": a name of 1–20 characters, unique among the live containers, ignoring case; containers are renamed and deleted there. A new batch can name a container (HV-01), not required; only containers that hold no batch at the moment are offered, and scanning the label of a container picks it (QR-45). Containers have QR labels (QR-42 to QR-47). A batch remembers its container, also after the container is emptied or deleted (then shown as "deleted container"). |
| HV-27 | A batch in a container is emptied with "Container emptied" (date today, not in the future): the container is free again for the next batch, and the batch keeps the container and the date it was emptied on. |

### Container Types
*Added 2026-11-07 ([ADR 0062](../07-decisions/0062-label-size-and-prefix-per-type.md)):* containers of different kinds, such as buckets and barrels, get labels of their own size and prefix.

| ID | Criterion |
|---|---|
| HV-28 | Under More → Honey harvest → Containers, "Container types" lists the container types by name: name (1–20 characters, unique among the live container types, ignoring case), prefix (as HT-14, offered from the name) and an optional label size (as HT-13); they are added, edited and deleted there. A type that a live container has cannot be deleted; the app says how many containers have it. A container whose type was deleted on another device shows "deleted type" and uses the label page of the settings. |
| HV-29 | A container has an optional container type, picked when it is added or renamed (HV-26), "No type" by default; a container created from a scanned label (QR-47) has none. The labels of a container take the size of its type (HT-13). |

### Tasks of a Container
*Added 2026-11-08 ([ADR 0064](../07-decisions/0064-tasks-of-apiaries-and-containers.md)):* work on the honey, such as stirring creamed honey or bottling, belongs to the container it is in.

| ID | Criterion |
|---|---|
| HV-30 | A task (WA-03) can name a container instead of a colony or an apiary. The task form offers the live containers by name, and the task's own container also when it was deleted. The due overview and the list of done tasks show the container's name with the task; a deleted container is shown as "deleted container", and its tasks stay. Tasks with a container are single rows (WA-17). |
| HV-31 | Tapping a container in the list of containers (HV-26) opens the container: its name and type, the batch it holds, which opens on a tap, or "free", and its open tasks, the earliest due first, with due date, marked when overdue, and person in charge; tapping a task opens it. "Add task" opens the task form with this container already chosen. Renaming, the type and deleting are in the edit symbol of its top bar (HV-26, HV-29). The list of containers shows the number of open tasks of each container. |
| HV-32 | The batch detail shows the open tasks of its container as in HV-31, with "Add task", as long as the batch is in it (HV-27). |

The batch date is the day the container was started. Extractions carry the amounts of the runs; entries (HV-03) stay for amounts per colony or for the whole extractor without a date, and count in the total as well.

For HV-04 and HV-20, both a comma and a point are accepted as decimal separator (`12,5` and `12.5`), whatever the app language. Thousands separators are not accepted.

## Changed Criteria
- HV-01: a batch also has a quality class and the switch "Quality mark South Tyrol" (HQ-01).
- HV-26: a container also has an optional container type (HV-29).
- HV-26: tapping a container opens it (HV-31); renaming and deleting moved into its top bar.
- HV-07: the colony view shows the removals (HV-12) and, per year, the estimated amount of its removals plus the entries recorded for the colony in batches; amounts from removals are marked as estimates.

## Out of Scope
- Jar labels with batch code
- Stock management of jars and sales
