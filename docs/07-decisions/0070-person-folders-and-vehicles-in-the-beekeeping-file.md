# 0070 – Person Folders, and Vehicles in the Beekeeping File

Date: 2026-11-12. Status: accepted. Extended by [0092](0092-the-creating-device-may-change-an-entry-for-another-person.md). Carries out [ADR 0032](0032-sync-format-2.md) for the person area.

## Context
[ADR 0032](0032-sync-format-2.md) splits the data into the beekeeping, person and business areas, each with a folder, so that staff see only their own hours and trips. M25 brings the first person records: time entries and trips. A trip needs a vehicle, and every driver must see the vehicles, but the vehicles are not secret.

## Decision
- **Person area:** one file `hivedirector-person-<person id>.json.gz` per person in a folder of its own, with the arrays `timeEntries` and `trips`. A device connects the folder of its own person and, for the management, of the persons it may see; the sync runs every connected folder in the same run with the same merge, and one failing folder does not stop the others. The business area gets its folder and file with M27, when the first business data exists.
- **Vehicles** are records of the beekeeping file (array `vehicles`): name, plate and whether it is active. They contain no personal data, and the trips of the person file refer to them, which is the allowed direction (person data refers to beekeeping data).
- **Header:** the file gets the fields `area` (`bees` or `person`) and, for a person file, `personId`, so that a file in the wrong folder is recognised. Sync format 10.
- **The local database** keeps all records together; the sync decides by the kind of record and its `personId` into which file a record goes.
- **Disconnecting** a folder keeps the records on the device, like the beekeeping folder.

## Alternatives
- **Everything in the beekeeping file, filtered in the app:** simplest, but everyone with the folder reads everybody's hours. Rejected; a filter in the app protects nothing.
- **Vehicles in the person files:** each person would keep their own copy of the vehicles, with duplicates and no common list. Rejected.
- **Vehicles in the business file:** drivers would need the business folder. Rejected.
- **One folder with the files of all persons:** one folder to connect, but every staff device could read all files. Rejected.

## Consequences
- The sync screen and the sync runner work with a list of folders; the beekeeping folder is the first.
- The vehicles of the premium area are stored in the free file; the gate ([ADR 0071](0071-premium-gate-as-a-port-open-as-a-preview.md)) hides the area, not the data.
- A person who never connected their folder keeps their records only on their phone.
