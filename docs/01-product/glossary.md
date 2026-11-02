# HiveDirector – Glossary

As of: 2026-11-02. Status: binding.

English terms are used in code, documents and the English UI. German terms are used in the German UI.

## Domain Terms
| English (code) | German | Meaning |
|---|---|---|
| Apiary | Bienenstand | A place where hives stand |
| Hive | Beute | The physical box. Carries the QR code and keeps it for life. |
| Colony | Volk | The bees. Can move from one hive to another. |
| Placement | Belegung | Which colony lives in which hive, and since when |
| Inspection | Durchsicht | One look into a colony on a given day |
| Treatment | Behandlung | A varroa or other treatment with a withdrawal period |
| Withdrawal period | Wartezeit | Number of days after a treatment before honey may be harvested again. Taken from the product label. |
| Harvest batch | Erntecharge | One extraction run, identified by a batch code |
| Harvest entry | Ernteposten | An amount within a batch, for one colony or for the whole extractor |
| Extractor | Schleuder | The honey extractor used for a batch |
| Reminder | Erinnerung | A stored, user-created reminder |
| Queen marking colour | Zeichenfarbe | Colour dot on the queen, derived from the year she hatched |
| Queen cells | Weiselzellen | Cells in which new queens are raised (play cups, swarm, supersedure, emergency cells) |
| Label page | Etikettenseite | Plain A4 page with a grid of QR labels, cut apart and laminated |

## Technical Terms
| Term | Meaning |
|---|---|
| Record | One stored instance of an entity, identified by its UUID |
| Tombstone | A deleted record that is kept with only its common fields, so the deletion can be synced |
| Hard reference | A reference to the record's parent. Deleting the parent deletes the record too (cascade). |
| Soft reference | A reference that survives the deletion of its target; the app shows "deleted …" or "no apiary" |
| Parent | The target of a record's hard reference |
| Cascade | Deleting a parent together with the records that hard-reference it, all with the same `deletedAt` |
| Synced version | `syncedVersion`: a record's `version` after this device's last successful sync. Kept locally, never synced; used to detect concurrent edits. |
| Device ID | Random UUID per app installation, used to break ties in the merge |
| Sync file | `hivedirector-bees.json.gz` in the folder the user selected (sync format 2; up to 0.10 `hivedirector-sync.json`) |
| SAF | Android Storage Access Framework: lets the user pick a folder; the app gets persisted access to it |
| Merge | Combining local records with the sync file's records according to the merge rules |
| Notice | A message to the user about a sync result that needs attention (e.g. a cancelled deletion) |
| Season default | The inspection interval that applies when a colony has no interval of its own |
| MVP | The first release, limited to the features listed in the requirements |
