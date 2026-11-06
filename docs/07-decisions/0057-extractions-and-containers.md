# 0057 – Extractions and Containers

Date: 2026-11-06. Status: accepted (proposed to the owner on 2026-11-06, to be confirmed with the specification). Amends [ADR 0055](0055-honey-removal-at-the-colony-batch-after-the-extraction.md).

## Context
ADR 0055 put the person who extracted on the batch. The owner added on 2026-11-06 that the extractions are saved separately, since a batch can hold several of them, by different people; that the honey type belongs to the removal and to the batch; and that containers are created by the beekeeper, filled with a batch, emptied again, while the batch remembers its container.

## Decision
- A new synced record **HarvestExtraction** (date, person, amount in kg) is a part of a batch. The batch has no person. The removals that were extracted belong to an extraction (`extractionId`), the amount is entered when recording the extraction and preset with their estimate.
- A removal carries its honey type. The batch has a honey type; an extraction with removals of another type asks whether the batch's type changes (HV-23).
- A new synced record **HarvestContainer** (a name). A batch names its container (`containerId`, optional) and the day it was emptied (`emptiedOn`). A container is free when no batch in it is not yet emptied; nothing else is stored.
- **HarvestEntry** stays for the amounts of earlier versions and for amounts per colony; the batch total adds extractions and entries.

## Alternatives
- **Extractions as entries without a colony, with date and person:** one record fewer, but an entry then means two things. Rejected.
- **A state on the container (full, empty):** has to be kept in step with the batch. Derived from the batch instead.

## Consequences
- Sync format 6 also gets `harvestExtractions` and `harvestContainers`; the database version 7 adds the tables and the new batch columns.
- Batch detail, the batch form and the More → Honey harvest area get the extractions and the containers.
