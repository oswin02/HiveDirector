# Feature – Queens and Breeding (Part 1)

As of: 2026-12-03. Status: binding for part 1, confirmed by the owner on 2026-11-18; the criteria marked as depending on the open questions keep their interim values. Taken up from the backlog (EXT-15) for milestone M28 on 2026-11-12. The owner breeds queens for the own need and for sale, with the Königinnenzüchter Südtirol / Südtiroler Imkerbund, and wants the Körung (testing for breeding suitability) in the app. Traits and scales follow the guide *Die Körung der Bienenrasse Carnica* of the Verband Bayerischer Carnicazüchter (VBC, 06.2016, © Gerhard Rischbeck); the guide is not copied into the repository. That Südtirol applies the same rules is an assumption ([open questions](../08-delivery/open-questions.md#ext-15-queens-breeding-and-pedigree)). Decision: [ADR 0072](../07-decisions/0072-queen-as-a-record-of-its-own.md). Premium as part of the business area ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

**Colony formation** (splits, swarms, purchases, merging) has its own specification: [colony formation](colony-formation.md). **[Queen rearing](queen-rearing.md)** with the development days has a specification of its own (M43). **Part 2** (after the answers of the Obmann): sale of queens, export for the association, breeding value and selection.

The app does not measure wings or judge the Körung. A Körstelle or the beekeeper does that; in South Tyrol many beekeepers do the Körung themselves. The app records what the beekeeper observes (guide chapter 2) and the results of the Körung (chapter 3), written in a Körung report, calculates the values of the guide on the device and shows whether they lie within the limits of the guide. The result of the association counts, not the app's.

## User Stories
- As a breeder, I keep each queen as a record with year, marking, mother, father or drone source, line and mating.
- As a breeder, I see the current queen of a colony and every queen it ever had, and I move a queen to another colony without losing her record.
- As a breeder, I see the pedigree of a queen over several generations.
- As a breeder, I rate gentleness and calmness on the comb at every inspection, so a season gives an average.
- As a breeder, I record needle tests and powdered sugar tests and see the percentages.
- As a breeder, I record the result of a Körung for a queen and see it against the limits.

## Acceptance Criteria

### Queen
| ID | Criterion |
|---|---|
| QN-01 | A queen can be saved with only a year or only a number; one of the two is needed. All other fields are optional. Fields: stud-book number, year (2000 to the current year), marked, clipped, breed (`CARNICA`, `BUCKFAST`, `LIGUSTICA`, `MELLIFERA`, `OTHER`), line (text), origin (`OWN_REARING`, `BREEDER`, `MATING_STATION`, `PURCHASED`, `SWARM`, `UNKNOWN`), notes, status. |
| QN-02 | The marking colour is calculated from the year (HM-23) and shown on the queen, in the colony list and on the colony. Without a year no colour is shown. |
| QN-03 | The status is `ACTIVE`, `REPLACED`, `DEAD`, `SOLD` or `LOST`, with a date. It can change between any two values. |
| QN-04 | The stud-book number is unique among the queens of the operation, ignoring case and spaces. A duplicate is rejected with a message. |
| QN-05 | The mother is chosen from the own queens or given as a text for a queen from outside. Not both. A queen cannot be her own mother or the mother of her own ancestors. |
| QN-06 | The father is `QUEEN` (insemination with a known father), `DRONE_COLONY` (a colony or mating station of known drones), `UNKNOWN` (own stand) or empty, with a text or a reference to an own queen. |
| QN-07 | The mating is `MATING_STATION`, `OWN_STAND`, `INSEMINATION` or empty, with the name of the station or the date. |
| QN-08 | The pedigree of a queen shows her mother and grandmothers as far as they are known, with year, number and line, up to the limit decided in the open questions (until then 5 generations). A mother outside the operation ends the chain. |
| QN-09 | The daughters of a queen are listed on her page. |

### Queens and Colonies
| ID | Criterion |
|---|---|
| QN-10 | A queen is assigned to a colony with a start date. A colony has at most one queen at a time. Assigning a second one closes the first one at the new start date. |
| QN-11 | The colony shows its current queen and its queen history, newest first, with the dates. |
| QN-12 | Moving a queen to another colony closes her assignment and opens a new one on the same day; the old colony has no queen from then on. The queen keeps her record. |
| QN-13 | Closing an assignment because the queen died or was replaced sets her status (QN-03) at the same time, unless the beekeeper declines. |
| QN-14 | The queen of an inspection, test or result is the one assigned to the colony on its date. Changing an assignment later does not change what was recorded. |
| QN-15 | Migration: every existing colony with `queenYear`, `queenMarked` or `queenNotes` gets a queen with these values and an assignment starting at the colony's creation date: the earliest start of its placements, else the day of its last change. Colonies without them get none. A sync file of the old format is converted the same way, and two devices converting the same colony end up with one queen. A test migrates from the old schema version. |
| QN-16 | The colony list and the colony detail show the queen badge and the colour from the current queen; without a queen no badge. HM-23 is met through the queen. |

### Traits at the Inspection (guide 2.1, 2.2, 2.6)
| ID | Criterion |
|---|---|
| BT-01 | An inspection can record gentleness (Sanftmut), calmness on the comb (Wabensitz) and swarming tendency (Schwarmtrieb) as 1 to 4 in steps of 0.5, or empty. Other values are rejected. 4 is the best (very gentle, firm on the comb, no queen cells). |
| BT-02 | A trait is chosen with the score field of [UI patterns](../05-ui/ui-patterns.md): a scale with the scores 4 to 1 on the left and the description of each score (text of the guide in own words) on its right, so the meaning stands next to the score while the beekeeper picks. Between two scores sits a smaller point for the half step (3.5, 2.5, 1.5). One tap on a line or a point picks it; tapping the chosen one again removes the score (not assessed). |
| BT-03 | The three traits are fields of the templates and quick actions ([templates](templates-and-quick-actions.md)) like the other inspection fields. |
| BT-04 | Per colony and season the app shows the average of gentleness and calmness and the number of recordings; below 4 recordings it says that the guide asks for 4 to 5. |
| BT-05 | Per colony and season the swarming tendency counts as the lowest recorded value. Emergency queen cells (`EMERGENCY`, `SUPERSEDURE`) do not lower it (guide 2.6). |

### Yearly Assessment (guide 2.3 to 2.5, 2.7)
| ID | Criterion |
|---|---|
| BT-06 | A colony has per year a breeding assessment with spring development (1 to 4, steps of 0.5), colony strength at the start of the early flow (1 to 4, steps of 0.5), and colony strength at in-wintering and at out-wintering in occupied bee streets (Wabengassen, a whole number from 0 to 30). All fields are optional. The two scores are chosen with the score field of BT-02, with the descriptions of the guide (2.4 and 2.5). The year is the year of the in-wintering; the out-wintering of the next spring is entered in the same assessment. A colony has at most one assessment per year, also after two devices created it. The list shows "out-wintering open" for an earlier year with an in-wintering and no out-wintering, and the field of the out-wintering names its spring (year + 1).  The overview of what is due lists an out-wintering that is still open ([reminders](reminders.md) RM-40). *Changed 2026-11-25 (#243):* the fields are measured at different times of the year, so "Add assessment" first asks what is recorded now: spring (spring development and colony strength, this year), in-wintering (bee streets, this year), out-wintering (bee streets, of the latest year with an open out-wintering, otherwise of last year) or the exclusion from breeding (BT-12). Each way shows only its fields and adds them to the assessment of the year, which is made when it does not exist yet, without changing its other values. An open out-wintering of the due overview opens the out-wintering way. A saved assessment opens with all four fields under the headings spring, in-wintering and out-wintering, to correct them. |
| BT-07 | The winter hardiness quotient is out-wintering divided by in-wintering. It is shown with the score 4 (about 1), 3 (about 0.75), 2 (about 0.5) or 1 (0.25 or less, or dead), assigned to the nearest: from 0.875 up the 4, from 0.625 the 3, from 0.375 the 2, below the 1. More than 1 is a 4. Without both values, or with an in-wintering of 0, no quotient. A colony with an out-wintering of 0 has the quotient 0 and the score 1. |
| BT-08 | The yield of a colony and year is the sum of the honey removals in kg (harvest). The yield quotient is the colony's yield divided by the average of all colonies of the operation in that year with a removal, rounded to two places. A removal without an amount counts nothing; the amount of a removal in combs is its estimate (HV-17), and a yield with an estimate in it is shown as "about". The colony shows the last three years with a removal, newest first, and the page of a queen the years of the colonies she headed. |

### Varroa Tolerance (guide 2.8)
| ID | Criterion |
|---|---|
| BT-09 | A needle test records colony, date, the number of cells tested (default 100) and the cells completely cleared after 24 hours. It shows the percentage cleared. The cleared count cannot exceed the cells tested. |
| BT-10 | A powdered sugar test records colony, date, weight of the container with bees, empty weight and the mites counted. It calculates the weight of the bees and their number (about 100 bees per 10 g) and the infestation in percent, rounded to one place (example: 152.4 g, 83.0 g, 5 mites gives 0.7 %). A gross weight below the empty weight is rejected. |
| BT-11 | Both tests are listed on the colony with their date and result, and attached to the queen of that date (QN-14). |
| BT-12 | A colony can be marked as excluded from breeding with the reason `CHALKBROOD`, `STONEBROOD` or `OTHER`. The mark shows on the colony and on the queen. The beekeeper removes it. *Changed 2026-11-21:* it is set in the section "Breeding assessment" of the colony detail, not among the Varroa tests, since its reasons are brood diseases. *Changed 2026-11-25 (#243):* it is one of the ways of "Add assessment" (a small form with the reasons and "Not excluded"); the section shows a line with the reason while the colony is excluded, and tapping it opens the same form. It stays on the colony. |

### Körung Result (guide 3)
| ID | Criterion |
|---|---|
| KO-01 | A Körung result is recorded for a queen with the date, the kind (`FULL`, `PARTIAL_1`, `PARTIAL_2`), the sample (workers, drones; the rules of the Körung name no others) and the number of individuals per sample (each optional). Wing indices cannot be calculated in the app; the app only stores them. |
| KO-02 | The result stores means of cubital index, hantel index and discoidal shift (each optional), and the counts of the classes of hair length (`SHORT`, `MEDIUM`, `LONG`), felt band width (`BROAD` = F, `EQUAL` = ff, `NARROW` = f), shell marks (`O/e`, `E`, `R`) for workers and drones and hair colour (grey, yellow, brown, black) of the workers. A count is 0 or more and the counts of one trait cannot exceed the individuals of its sample. The shares calculated from them (KO-04) are 0 to 100 and the shares of one trait add up to 100 (±1). |
| KO-03 | The result shows each trait against its limit: medium hair at most 30 % and long hair 0 %, felt band `EQUAL` (ff) at most 50 % and `NARROW` (f) 0 % (both after the DIB Zuchtrichtlinien for the Carnica, class F up to 100 %), large corners (`E`) at most 30 %, rings 0 %, hair colour 100 % grey (guide); the limits apply to the workers, the shell marks of the drones are shown without a limit ([open questions](../08-delivery/open-questions.md#ext-15-queens-breeding-and-pedigree)). A trait without counts shows no check. The wording says "within the limits", not "approved", and names the source of each limit. The limits are in one place so that the rules of the Südtiroler Imkerbund can replace them ([open questions](../08-delivery/open-questions.md#ext-15-queens-breeding-and-pedigree)). |
| KO-04 | The percentages of a trait are calculated from the counts as entered, to one place: 35 short and 15 medium (50 individuals counted) give 70 % and 30 %. A limit is checked on the exact share, not on the rounded one. |
| KO-05 | A result holds up to 3 attachments, the Körung report of a Körstelle or of the beekeeper, each an image or a PDF (AT-03), taken with the camera in the app or chosen from the system picker, shown as small pictures with a PDF opened in a viewer ([attachments](attachments-and-register.md)). An attachment is removed after a confirmation (AT-08). Deleting the result or the queen deletes its attachments with it (AT-09). With a closed gate the attachments stay in view, none can be added or removed (QN-17). |
| KO-06 | A queen's page lists her results, newest first, and the tests and traits of the colonies she headed. |
| KO-07 | The form of a Körung result is written for beekeepers who hold only the Körung report, from a Körstelle or their own. It opens with a sentence saying that the numbers are copied from that report and that the app only stores them. It groups the fields under the headings "samples", "wing measurements", "features of the workers" and "features of the drones", each with one sentence of explanation. Hair length and felt band say in a few words what they are. Every class is named in plain words with its letter, shows the limit next to it when it has one, and each trait shows how many individuals are counted against the sample. The verdict names the traits outside the limits and says that it is no approval. Terms that no source explains (the shell marks, the discoidal shift, the hair colour) stay without an explanation until the open question is answered. |

### Views and Sync
| ID | Criterion |
|---|---|
| QN-17 | Recording a queen with year, marking and notes and assigning her to a colony is part of both views. The breeding functions (pedigree, traits and tests per queen, Varroa tests, breeding assessment, Körung result, evaluations) show only in the extended view ([business area](business-area.md) BU-02). *Changed 2026-11-20 (ADR 0083):* previously they followed the gate of the business area. |
| QN-18 | Queens, assignments, assessments, tests and results sync like the other records of the beekeeping file ([sync](sync.md)); two devices that change the same queen merge by the rules of the sync. Two open assignments of one colony after a sync leave the one with the latest start as the current queen (as SY-19 for placements); the records stay. |
| QN-19 | Reading and writing the new records adds their changes to the error trail without content (error log); the new tables are in `RecordChangeTrail.TABLES`. |

## Out of Scope (part 1)
- Measuring wings from photos or the Pexa evaluation
- Queen rearing with development days ([queen rearing](queen-rearing.md), M43); sale of queens, export, breeding value (part 2)
- Mating stations as records of their own: specified with [queen rearing](queen-rearing.md) (M43, RS-23)
- Data from the association's database (open question: interface of Beebreed.de)

## Open Points
See [open questions – EXT-15](../08-delivery/open-questions.md#ext-15-queens-breeding-and-pedigree). Criteria that depend on the answers (units, limits, years) are marked in the text.
