# HiveDirector – Glossary

As of: 2026-12-03. Status: binding.

English terms are used in code, documents and the English UI. German terms are used in the German UI.

## Domain Terms
| English (code) | German | Meaning |
|---|---|---|
| Apiary | Bienenstand | A place where hives stand |
| Hive | Beute | The physical box. Carries the QR code and keeps it for life. |
| Colony | Volk | The bees. Can move from one hive to another. |
| Placement | Belegung | Which colony lives in which hive, and since when |
| Inspection | Durchsicht | One look into a colony on a given day |
| Feeding | Fütterung | Feed given to a colony, with the feed, the amount in litres or kilograms and the product (FD-04) |
| Combs and boxes | Waben und Zargen | What the beekeeper gave (+) or took (−) at a colony: combs, foundation, brood and food combs, drone frames and honey supers (CB-02) |
| Drone frame | Baurahmen | An empty frame the bees fill with drone brood, which is cut out against the Varroa mite |
| Honey super | Honigraum | A box with honey combs put on top of the brood box |
| Treatment | Behandlung | A varroa or other treatment with a withdrawal period |
| Withdrawal period | Wartezeit | Number of days after a treatment before honey may be harvested again. Taken from the product label. |
| Harvest batch | Erntecharge | Honey with a batch code and a honey type, in a container; it can hold several extractions |
| Container label | Behälteretikett | A label with a QR code for a container (QR-42) |
| Extraction | Schleuderung | One run of extracting combs, by one person, with the amount in kg |
| Container type | Behältertyp | A kind of container, such as a bucket or a barrel, with its prefix and label size |
| Container | Behälter | A vessel the beekeeper creates; it holds a batch until it is emptied, the batch remembers it |
| Harvest entry | Ernteposten | An amount within a batch, for one colony or for the whole extractor |
| Honey removal | Honigentnahme | Full combs of the honey chamber taken from a colony at an apiary, before the extraction; with an estimated amount |
| Extractor | Schleuder | The honey extractor used for a batch |
| Event | Termin | A date of the operation in the calendar that is no task, e.g. a meeting or a migration, with an optional end date and time (CA-01) |
| Task | Aufgabe | Something to do by a date, for a colony, an apiary or neither, optionally with a person in charge; up to 0.11 "reminder" |
| Person | Person | Someone who works in the operation; not an account |
| Extended view | Erweiterte Ansicht | The view of a device that shows the business area and the breeding functions; the simplified view hides them (BU-02) |
| Business area | Bereich Business | The part of the app for running an operation: working hours, vehicle logbook, money, stock, sales and evaluations; shown in the extended view ([ADR 0083](../07-decisions/0083-simplified-and-extended-view.md)) |
| Time entry | Zeiteintrag | The working time of a person on a day, with an activity (TT-01) |
| Trip | Fahrt | A drive with a vehicle, with distance and purpose, in the vehicle logbook (VL-02) |
| Person folder | Personenordner | The sync folder with the file of one person's hours and trips (BU-04) |
| Inspected today | Heute durchgesehen | A colony with an inspection dated today; up to 0.17 the colonies of an apiary were inspected in a "round" |
| Stay | Standzeit | A hive standing at an apiary from one date to another; the stays are the hive's history of apiaries |
| Migration | Wandern | Moving hives with their colonies to another apiary on a date |
| Colony formation | Völkerbildung | Forming a colony by a split, a swarm caught, a purchase or a merge, recorded with its mother colony and queen (CF-03) |
| Brood split | Brutableger | A new colony made of brood combs and bees of a colony, with a queen cell or a queen |
| Flying split | Flugling | A new colony made of the flying bees of a colony |
| Artificial swarm | Kunstschwarm | A new colony made of bees shaken from several combs, without brood |
| Shaken swarm | Kehrschwarm | A colony formed by shaking the bees from the combs into a new box |
| Queen marking colour | Zeichenfarbe | Colour dot on the queen, derived from the year she hatched |
| Queen cells | Weiselzellen | Cells in which new queens are raised (play cups, swarm, supersedure, emergency cells) |
| Rearing series | Zuchtserie | One round of grafting with its dates, colonies and counts |
| Grafting | Umlarven | Moving young larvae into queen cups |
| Starter colony | Starter (Anbrüter) | Queenless colony that accepts the grafted larvae |
| Finisher colony | Finisher (Pflegevolk) | Colony that rears the accepted cells to the end |
| Mating nuc | Begattungskästchen | Small box in which a young queen mates |
| Mating station | Belegstelle | Remote place with chosen drone colonies where young queens mate |
| Station warden | Belegstellenwart | Person who runs a mating station |
| Label page | Etikettenseite | Plain A4 page with a grid of QR labels, cut apart and laminated |
| Hive type | Beutentyp | The kind of box, e.g. Dadant or mating nuc; predefined or an own type of the operation |
| Template | Vorlage | A prepared treatment, task or inspection that creates ordinary records |
| Quick action | Schnellaktion | A template shown as a button on the colony detail |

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
