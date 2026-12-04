# Feature – Colony Formation and the Breeding Area

As of: 2026-12-03. Status: binding for the scope, confirmed by the owner on 2026-11-19. Taken up for milestone M30 with the new bottom bar ([ADR 0078](../07-decisions/0078-bees-and-breeding-areas-in-the-bottom-bar.md)). Decisions of the owner on 2026-11-19: colony formation is more than splits (splits, swarm caught, shaken swarm, purchase, merging); the mother colony, the frames, the queen and follow-up tasks are recorded; it starts from the mother colony and from the new area "Breeding", through the same screen; the new colony goes into an existing empty hive or a new hive made in the same step.

Colonies are formed by splitting one, catching a swarm, buying one or merging two. Until now the colony only carried a label for its origin (`origin`, `originNotes`) that the beekeeper typed after the fact. Colony formation records the event as it happens, in one step: the new colony, its hive, the queen it gets, the link to its mother colony and the tasks that follow, so the line of the colonies (which colony came from which) is known like the pedigree of the queens.

## User Stories
- As a beekeeper, I make a brood split from a strong colony and have the new colony, its box and its queen cell recorded in one step.
- As a beekeeper, I catch a swarm and record it, with the colony it probably came from if I know it.
- As a beekeeper, I buy a colony or a package and record where it came from.
- As a beekeeper, I merge two weak colonies and say which queen stays.
- As a beekeeper, I am reminded to check the new queen when the time has come.
- As a beekeeper, I see from which colony a colony was formed and which colonies came from a colony.

## Acceptance Criteria

### The Area "Breeding"
| ID | Criterion |
|---|---|
| CF-01 | The area "Breeding" ([ADR 0078](../07-decisions/0078-bees-and-breeding-areas-in-the-bottom-bar.md)) starts with a page of three modules, each a line with a count: "Queens" (the queen list of QN-01, the number of active queens), "Colony formation" (opens the form of CF-04) and "Formed colonies" (CF-12, the number of colonies formed this year). These three modules do not depend on the view (BU-03); the extended view adds the modules of [queen rearing](queen-rearing.md) (RS-02, RS-20, QN-17). *Changed 2026-12-04 for M43:* before, nothing on the page depended on the view. |
| CF-02 | The detail of an active colony has the action "Form colony", which opens the form with this colony as the mother colony. The module "Colony formation" of the area "Breeding" opens the same form without a mother colony. Both lead to one screen. |

### The Kinds
| ID | Criterion |
|---|---|
| CF-03 | A formation has one of the kinds `BROOD_SPLIT` (Brutableger), `FLYING_SPLIT` (Flugling), `ARTIFICIAL_SWARM` (Kunstschwarm), `SHAKEN_SWARM` (Kehrschwarm), `SWARM_CAUGHT` (Schwarm eingefangen), `PURCHASED` (Zukauf of a colony or nucleus), `PACKAGE` (Paketbienen) and `MERGE` (Völker vereinigen). The first four are splits. The origin of the new colony is set from the kind: splits `SPLIT`, `SWARM_CAUGHT` `SWARM`, `PURCHASED` `PURCHASED`, `PACKAGE` `PACKAGE`; a merge forms no colony and sets none. |

### The Form
| ID | Criterion |
|---|---|
| CF-04 | The form asks for the kind, the date (today by default, not in the future) and notes (optional). The mother colony is required for a split and a merge, optional for `SWARM_CAUGHT` ("the colony it probably came from") and not asked for `PURCHASED` and `PACKAGE`, which have a text "From whom or where" (up to 60 characters, optional) instead. For a split, the number of brood combs and of food combs taken (each 0 to 30, optional) are asked. The mother colony is chosen from the active colonies (LO-12). |
| CF-05 | The new colony (all kinds except a merge) has an optional name and goes into a hive: an existing hive without an open placement (HM-21), or a new hive made in the same step with its number (HM-10 to HM-12, HM-17), its type (nucleus box for a split by default, HT-01) and its apiary (the apiary of the mother colony by default). The new colony starts on the date of the form. Nothing is saved before "Save". |
| CF-06 | The queen of the new colony is `CELL` (a queen cell was given), `QUEEN` (a queen was given, chosen from the queens without an open assignment, QN-10, or made in the same step with year and number only, QN-01) or `NONE` (the colony raises its own, or the queen came with the swarm or the purchase and is recorded later). With `QUEEN` she is assigned to the new colony from the date (QN-10, QN-12); the other two assign nobody. *Planned for M43:* with `CELL` a rearing series can be named ([queen rearing](queen-rearing.md), RS-32). |

### Saving
| ID | Criterion |
|---|---|
| CF-07 | Saving creates in one transaction the colony with its origin and the notes, the new hive if asked, the placement, the formation record, the queen assignment and the follow-up tasks (CF-14). It changes nothing at the mother colony: no status, no placement, no record. A rejected input saves nothing; a mother colony or hive deleted in the meantime shows a message. |

### Merging
| ID | Criterion |
|---|---|
| CF-08 | A merge asks for the colony that stays, the colony that is merged in (both active, not the same) and which queen continues: the one of the colony that stays or the one of the merged colony. The merged colony gets the status `MERGED` on the date, which closes its placement (HM-24). The queen that does not continue ends her assignment on the date with the status `REPLACED` (QN-13); the queen of the merged colony who continues is assigned to the colony that stays (QN-12). The formation record belongs to the colony that stays. |

### The Line of the Colonies
| ID | Criterion |
|---|---|
| CF-09 | A formation is the record `ColonyFormation` of the colony that was formed (the one that stays for a merge): kind, date, mother colony, frames, queen choice and queen, the text of the source, notes ([data model](../03-domain/data-model.md#colonyformation)). A colony has any number of formations: the one that formed it and the merges into it. |
| CF-10 | The colony detail shows how the colony was formed ("Brood split from <mother colony> on <date>", "Swarm caught on <date>", "Bought from <text>") with a tap to the mother colony, and "Colonies formed from this colony" with their kind and date. A colony whose formation is deleted shows its origin as before (`origin`, `originNotes`). |
| CF-11 | The mother colony of a formation is a soft reference: a deleted mother colony is shown as "deleted colony" and the formation stays. Deleting the formed colony deletes its formations with it (HM-25). Deleting a formation removes the record only, not the colony. |
| CF-12 | "Formed colonies" lists the formations, newest first, with date, kind, the mother colony and the new colony, and can be filtered by year and kind. A tap opens the formation (CF-13). |
| CF-13 | A saved formation can be changed (date, notes, frames, the text of the source) and deleted after a confirmation. Kind, mother colony and queen do not change after saving: another kind is another formation. The hive of the colony is not part of it. |

### Follow-up Tasks
| ID | Criterion |
|---|---|
| CF-14 | A switch "Create follow-up tasks" (on by default) adds ordinary tasks ([reminders](reminders.md), WA-01 to WA-03) for the new colony, due on the date plus the days in the table, in the person in charge of this device. Days confirmed by the owner on 2026-11-19: a split with `QUEEN`: "Check that the queen was accepted" +3, "Look for eggs" +14; with `CELL`: "Check that the queen has hatched" +12, "Look for eggs" +28; with `NONE`: "Check the queen cells" +9, "Look for eggs" +35. `ARTIFICIAL_SWARM` and `SHAKEN_SWARM`: "Check combs built and feeding" +7, "Look for eggs" +14. `SWARM_CAUGHT`, `PURCHASED`, `PACKAGE`: "Check queen, brood and stores" +7. `MERGE`: "Check the merged colony" +7. The task texts name the colony. The tasks are not tied to the formation after they are made. |

### Views and Sync
| ID | Criterion |
|---|---|
| CF-15 | Colony formation and the area "Breeding" are part of both views (BU-03); the further modules of the area follow their own criteria (RS-20). *Changed 2026-11-20:* "both views" instead of "whatever the gate says" (ADR 0083). |
| CF-16 | Formations sync like the other records of the beekeeping file ([sync](sync.md)): two devices that form a colony from the same mother colony produce two colonies and two formations. A formation of a colony that arrives deleted is deleted with it (SY-15). |
| CF-17 | Reading and writing formations adds their changes to the error trail without content (error log); the new table is in `RecordChangeTrail.TABLES`; a note, a text of the source or a name is never part of a message. |

## Out of Scope
- Queen rearing with grafting, starter and finisher colonies and the development days ([queen rearing](queen-rearing.md), M43)
- The queen of the mother colony as the mother of the queen cell: a queen made in CF-06 has no mother (the pedigree is entered in her page)
- Following the combs: the app does not count the combs of the mother colony
- Labels for the new hive: printed from the hive as before (HM-14, QR-10)

## Open Points
See [open questions – colony formation](../08-delivery/open-questions.md#colony-formation-m30).
