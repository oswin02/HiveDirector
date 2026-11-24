# 0090 – The Beekeeping Sync File Per Year and Conflict Copies

Date: 2026-11-24. Status: accepted. Extends [0032](0032-sync-format-2.md); the merge stays as decided in [ADR 0003](0003-merge-by-version-counter.md). Closes the open points "sync file without limit" of the [open questions](../08-delivery/open-questions.md#large-operations-over-many-years-review-of-2026-11-17).

## Context
With the ten-year reference data the compressed beekeeping file is 9.8 MB ([ADR 0089](0089-reference-data-of-ten-years.md)), about 1 MB more per year, and every change uploads it whole. Over mobile data, with ten people saving inspections, that is too much. The cloud apps also sometimes keep two simultaneous writes as conflict copies, which the app ignores.

## Decision
- **Files per year.** Dated records of the kinds inspection, treatment, needle test, sugar test and comb change dated before the previous calendar year move out of `hivedirector-bees.json.gz` into `hivedirector-bees-<year>.json.gz`, one file per year, in the same folder. The main file keeps everything else (structure, placements, harvest, tasks, people, the current and the previous year) and lists the year files with their fingerprints in `yearFiles`. Format 24.
- **Reading and writing.** A sync run merges the main file and all year files as one set of records. A file is written only when its content changed, so a normal sync uploads the main file only. A record that sits in the wrong file ends up in the right one at the next write; the merge goes by record ID as before. A year file that is missing is not damaged: its records are written again from the local data.
- **Tombstones** stay as they are: removed after 180 days ([sync format](../04-architecture/sync-format.md#tombstone-cleanup), SY-11). They always stay in the main file.
- **Conflict copies.** A file in the folder named like a sync file with something added by the cloud app (`hivedirector-bees (1).json.gz`, `… conflicted copy …`) is read as further input of the merge. The app never deletes it on its own; the sync screen offers to delete the merged copies after a confirmation, and says how many it merged.
- Limits (to be measured at the end of the milestone): with the ten-year reference data the main file is smaller than 4 MB and a year file smaller than 2 MB.

## Alternatives
- **An archive file for everything older than N years:** fewer files, but the archive keeps growing and is rewritten at every correction. Rejected.
- **Only a more compact encoding:** an estimated 30 to 40 % less, but the growth stays. Rejected as the only measure.
- **Removing tombstones after a year:** the cleanup is already 180 days, and a longer period keeps the file larger. Rejected.
- **Only a notice for conflict copies:** the data of the second writer stays out of the merge until someone merges by hand. Rejected.
- **Deleting merged conflict copies automatically:** the app would delete files in the user's cloud folder that it did not write. Rejected.

## Consequences
- A device that downloads the folder for the first time reads every year file once; later runs skip year files whose fingerprint, listed in the main file, did not change.
- Devices with an older app see `formatVersion` 24 and ask for an update (SY-08).
- Records refer to each other by ID across files exactly as inside one file, so SY-15 and the checks after the merge work on the union.
