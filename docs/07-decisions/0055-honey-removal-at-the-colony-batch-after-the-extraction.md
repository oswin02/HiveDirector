# 0055 – Honey Removal at the Colony, the Batch After the Extraction

Date: 2026-11-06. Status: accepted (proposed to the owner on 2026-11-06, to be confirmed with the specification). Amended by [ADR 0057](0057-extractions-and-containers.md).

## Context
The honey harvest is its own area under More: a batch first, then the amount per colony in it ([honey harvest](../02-features/harvest.md)). The owner asked on 2026-11-05 for the workflow of a treatment or an inspection, and described the real process on 2026-11-06: the honey is fetched at an apiary and the removal is written down per colony. All combs are then extracted together, and the honey goes into a container that gets the batch number. One container can hold the honey of several extraction runs. So the amount per colony is known when the combs are taken, but the batch only after the extraction, and the kilograms only as an estimate until the container is weighed.

## Decision
- A new synced record **HarvestRemoval** records what is taken from a colony: date, the number of full combs of the honey chamber or an amount the beekeeper weighed in kg, the amount (estimated or entered) and, once known, the batch. It is recorded from the colony, or in a scan mode that goes from hive to hive.
- The estimate is the number of combs times the weight of a full honey comb of the colony's hive type (HV-20), saved with the removal. Only full combs of the honey chamber count; half-full combs are added up to full ones (HV-16).
- A removal has no batch at first. In the batch, the beekeeper adds the open removals that went into the container, and corrects the real amount in the batch. The colony keeps showing the estimate.
- The person who removed the honey is on the removal, the person who extracted it on the batch (HV-25), because they are often different people.
- The existing **HarvestBatch** (the container with its code) and **HarvestEntry** (an amount in a batch, with or without a colony) stay as they are, so the batches and entries of earlier versions keep working. The batch total is still the sum of its entries (HV-06); the estimate of the added removals is shown next to it and can be taken over as an entry.
- Hive types that allow no removal (nucleus box, mating nuc) get no removal button (HV-18).

## Alternatives
- **Choose the batch in the removal form:** keeps the model, but the batch code is not known when the combs are taken. Rejected by the owner's description.
- **Extraction run as a record of its own:** exact for a container filled in several runs, but one more screen and record for little gain; the beekeeper adds one entry per run. Rejected for now.
- **Kilograms per colony from the weighed batch:** the combs are extracted together, so a real amount per colony does not exist. Rejected; the colony shows the estimate.

## Consequences
- New table and sync record `harvestRemovals`: database version 7, sync format 6 with an upgrade step 5→6 that adds the empty list, with tests for both (like every format change).
- Colony view, the scan mode and the harvest overview get the new flow; batch detail gets the open removals.
- Deleting a batch frees its removals instead of deleting them; they are colony data, not batch data.
