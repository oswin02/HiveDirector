# Feature – Templates and Quick Actions

As of: 2026-11-20. Status: binding. Taken up from the backlog (EXT-08) for milestone M17 on 2026-11-04. Agreed with the project owner on 2026-11-04: a treatment template may carry withdrawal days the beekeeper entered from the product label ([ADR 0043](../07-decisions/0043-withdrawal-days-in-templates.md)).

Recurring work on many colonies takes few taps: a prepared action is applied to the colony on screen with one tap, to the colonies selected at an apiary, or to one colony after another by scanning their hives. Selecting colonies by scan for a treatment or a task already came with M13 (WA-08 to WA-10); this spec adds the templates. Fields: [data model](../03-domain/data-model.md#template). Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper, I prepare "oxalic acid trickled, 50 ml, my withdrawal days" once and record it on each colony with one tap.
- As a beekeeper, I scan hive after hive and every colony gets the treatment, without opening a form.
- As a beekeeper, I give every colony "add honey super in 7 days" from a template.
- As a beekeeper, I record a short inspection with my usual values ("queen seen, eggs seen, strength 4") with one tap and change only what differs.
- As a beekeeper, I take back a batch when I scanned the wrong hives.

## Acceptance Criteria

### Templates
| ID | Criterion |
|---|---|
| TP-01 | Templates are listed under "More"; there the beekeeper adds, edits and deletes them and sets their order. A template has a kind (treatment, task or inspection) and a name. The name is trimmed, has 1–40 characters and is unique among the live templates, ignoring case. Other names are rejected with a message. The kind cannot change after saving. |
| TP-02 | A treatment template holds the product (required), the dose, the length in days (1–60, empty for one day), the withdrawal days (0 or more, empty) and notes. The withdrawal-days field starts empty and is filled only by the beekeeper; the app never suggests a value (RM-11, [ADR 0043](../07-decisions/0043-withdrawal-days-in-templates.md)). |
| TP-03 | A task template holds the title (required), the days until it is due (0–365, default 0), the person in charge and notes. |
| TP-04 | An inspection template holds any of the values of an inspection (IN-01 to IN-07: strength, brood frames, eggs, open and capped brood, queen seen, queen cells, queenless suspected, food stores, and the breeding traits gentleness, calmness and swarm tendency, BT-03; *changed 2026-11-20:* the combs given and taken, IN-14) and notes; at least one of them is set. |
| TP-05 | A record created from a template is an ordinary record: date today, the dates and values from the template, and for an inspection or a treatment this device's person (WA-02). A task's due date is today plus its days, a treatment's end date today plus its length minus one day. The record does not refer to the template; changing or deleting the template does not change it. The usual rules apply, e.g. the inspection's hive (data model) and the notifications (RM-35). |

### Quick Actions
| ID | Criterion |
|---|---|
| TP-10 | A template can be marked as a quick action. The colony detail of an active colony shows the quick actions as buttons next to "Record inspection", in the order of the templates; at most four, more open from a "More actions" button. *Changed 2026-11-20:* they stand among the actions below the header (HM-44). |
| TP-11 | Tapping a quick action whose template holds every required value saves the record at once (TP-05) and shows a message with "Undo", which deletes the record again. A treatment template without withdrawal days instead opens the treatment form filled from the template, with the withdrawal days empty. |
| TP-12 | An inspection template can also be applied in the inspection form: "Fill from template" sets the template's values in the fields that are still empty and leaves the rest as entered; a row of the combs given and taken (IN-14) at 0 counts as empty. |

### Many Colonies at Once
| ID | Criterion |
|---|---|
| TP-20 | For the colonies selected at an apiary (WA-08), "Apply template" creates one record per colony from the chosen template (TP-05), in one transaction, and a summary says how many records were saved. |
| TP-21 | "Scan with template" starts from the template list or the apiary: after choosing a template, every scanned hive with a colony living in it gets the record at once (TP-05), with a short vibration and a message naming the colony. A hive without a colony, a colony already recorded in this batch, a deleted hive, a label no hive was created for and a code in another format show a notice, and scanning goes on. Hives of every apiary may be scanned. A treatment template can name the purchase of the medicine once before the first scan (TR-09); with purchases to choose from, the camera starts only after that step. |
| TP-22 | A treatment template without withdrawal days asks for them once before the first record of TP-20 or TP-21; the field starts empty and is never pre-filled (RM-11). The purchase of a medicine (TR-09) is asked in the same step. |
| TP-23 | At the end of a batch (TP-20, TP-21) a summary lists the colonies with a record and the notices. "Undo all" deletes the records of this batch, as long as the summary is open; a record changed since is kept and named. |
| TP-24 | In the template list, a template that is a quick action (TP-10) shows a small bolt symbol after its name; the list has no checkboxes. The mark is a switch "Show as quick action" in the form of the template. |

## Changed Criteria
- RM-11: the withdrawal days stay empty in every form unless the beekeeper entered them in a template (TP-02, [ADR 0043](../07-decisions/0043-withdrawal-days-in-templates.md)).

## Out of Scope
- Feeding as a record of its own ([backlog EXT-20](../08-delivery/backlog.md#ext-20--feeding)); until it exists, feeding is written in a task or in the notes
- Templates that create several records at once, e.g. a treatment and a task
- Templates per apiary or per person
- Templates for harvest entries
