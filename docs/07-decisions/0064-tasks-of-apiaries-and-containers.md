# 0064 – Tasks of Apiaries and Containers

Date: 2026-11-08. Status: accepted. Extends WA-03 and HV-26.

## Context
A task can name an apiary since M13 (WA-03), but only the due overview shows it: the apiary itself neither lists its tasks nor offers to add one. Work on the honey, such as stirring creamed honey or bottling, has no place at all; the beekeeper writes it as a task without a subject and has to remember which container is meant.

## Decision
- A task names at most one subject: a colony, an apiary or a honey container. `Task.containerId` is a new soft reference; a deleted container leaves its tasks with "deleted container" (HV-30).
- The colony list of an apiary shows the open tasks of the apiary above the colonies, and its menu adds one (WA-21, WA-22). The tasks of its colonies stay on the colonies.
- A container gets a screen of its own, opened from the list of containers: its batch, its open tasks and "Add task" (HV-31). The batch detail shows the tasks of its container while the batch is in it (HV-32), so scanning a container (QR-45) still opens the batch and shows the work on it.
- Database version 9 adds the column; sync format 8 adds the field, `null` in files of format 7.

## Alternatives
- **Several subjects per task:** a task for an apiary and a container at once has no use in practice and would make the due overview's rows (WA-17) and the form harder. Rejected.
- **Tasks on the batch instead of the container:** the work is done on what stands in the room, and a container may need work while it is free, e.g. cleaning. Rejected.
- **Scanning a container opens the container instead of the batch:** one more tap to the batch in the frequent case of recording an extraction. Rejected; the batch shows the container's tasks instead.
- **A section with the tasks in the apiary overview:** the overview is for choosing an apiary; the tasks belong where the work at the apiary starts. Rejected.

## Consequences
- The task form offers containers next to colonies and apiaries, and picking one clears the others.
- Tasks with a container are single rows in the due overview, like tasks with an apiary.
