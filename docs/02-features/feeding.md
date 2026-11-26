# Feature – Feeding

As of: 2026-11-26. Status: binding, confirmed by the owner on 2026-11-26 ([ADR 0097](../07-decisions/0097-feeding-as-a-record-with-a-fixed-feed-list.md)). Taken up from the backlog (EXT-20) for milestone M35. Decisions of the owner on 2026-11-26: the feed is chosen from a fixed list with an optional text for the product; the unit follows from the feed (litres for liquids, kilograms for the rest); a feeding does not move the next inspection and can create a follow-up task; the colony detail shows the totals per calendar year.

Until now feeding was written in a task or in the notes (TP out of scope). Feeding becomes a record of the colony of its own, like combs and boxes ([combs and boxes](combs-and-boxes.md)): the beekeeper sees what each colony was fed and when, and how much in a year. A template kind "Feeding" makes it work as a quick action, for the colonies selected at an apiary and scanning hive after hive ([templates and quick actions](templates-and-quick-actions.md)). Fields: [data model](../03-domain/data-model.md#feeding). Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper, I record from the colony that I gave 5 litres of sugar syrup 3:2, without filling in an inspection.
- As a beekeeper, I feed all colonies of an apiary in the autumn and record it for every colony in one go, or hive after hive by scanning.
- As a beekeeper, I see on the colony how much it was fed this year.
- As a beekeeper, I am reminded to feed again in a week.

## Acceptance Criteria

### The Feeds
| ID | Criterion |
|---|---|
| FD-01 | The feed is one of a fixed list, in this order: `SYRUP_1_1` (sugar syrup 1:1), `SYRUP_3_2` (sugar syrup 3:2), `INVERT_SYRUP` (invert syrup, e.g. a ready-made feeding syrup), `FONDANT` (fondant, Futterteig), `HONEY` (honey), `POLLEN_SUBSTITUTE` (pollen substitute) and `OTHER` (other). The list is not editable. |
| FD-02 | The unit follows from the feed: litres for `SYRUP_1_1`, `SYRUP_3_2` and `INVERT_SYRUP`, kilograms for `FONDANT`, `HONEY` and `POLLEN_SUBSTITUTE`. For `OTHER` the beekeeper chooses litres or kilograms (kilograms by default). |

### The Form
| ID | Criterion |
|---|---|
| FD-03 | The actions of the colony detail (HM-44) have the button "Feeding", which opens the form for a new feeding of this colony. |
| FD-04 | The form has the date (today for a new feeding, not in the future), the feed (required, no default for a new feeding), the product (text up to 40 characters, optional, e.g. "Apiinvert"), the amount (optional; greater than 0 and at most 100 in the unit of FD-02, with up to two decimals, the unit shown next to the field), the person (this device's person for a new feeding, WA-02) and notes. A feeding without a feed is not saved and the form says so. |
| FD-05 | A feeding stores the hive of the colony's placement on its date (as IN-06), determined again on every save. |
| FD-06 | A new feeding shows the switch "Remind me to feed again", off by default, with "In days" (7 by default, 1 to 60). Saving with the switch on creates the task "Feed again" for the colony, due on the date of the feeding plus these days, in the person in charge of this device (WA-03). Editing a feeding creates no task. |
| FD-07 | Opening a feeding of the history shows the same form with its values; saving increases its `version`, "Delete" deletes it after a confirmation. Deleting a colony deletes its feedings with it (HM-25). |
| FD-08 | A feeding is no inspection: it does not change the next inspection due (IN-12, RM-42) and does not show in the due overview. |

### On the Colony
| ID | Criterion |
|---|---|
| FD-09 | The colony history and "Recent" (HM-42, HM-45) show each feeding as "Feeding" with its date, the amount with its unit when there is one, the feed and the product, e.g. "5 l sugar syrup 3:2" or "2.5 kg fondant · Apifonda". Tapping it opens the feeding (FD-07). |
| FD-10 | Below its actions, next to the honey supers and drone frames (CB-07), the colony detail shows "Fed in <year>: 18 l · 2.5 kg", the sum of the amounts of the colony's feedings dated in the current calendar year, one sum per unit, litres first; a unit without an amount is left out, and the line is not shown when there is no amount this year. Tapping it opens "Feedings" (FD-11). |
| FD-11 | "Feedings" of a colony lists its feedings newest first, grouped by calendar year; each year's heading shows the sum per feed and unit, in the order of FD-01, e.g. "2026 · sugar syrup 3:2: 15 l · fondant: 2.5 kg". Tapping a feeding opens it (FD-07). |

### Templates
| ID | Criterion |
|---|---|
| FD-12 | Templates have the kind `FEEDING` besides treatment, task and inspection (TP-01). A feeding template holds the feed (required), for `OTHER` the unit, the product, the amount and notes (FD-01 to FD-04). It has no follow-up task (FD-06). |
| FD-13 | A feeding made from a template is an ordinary feeding (TP-05): date today, the values of the template, this device's person. As a quick action it is saved at once with "Undo" (TP-10, TP-11), for the selected colonies with "Apply template" (TP-20) and hive after hive with "Scan with template" (TP-21), with the summary and "Undo all" of TP-23. |

### Views, Sync and Error Log
| ID | Criterion |
|---|---|
| FD-14 | Feeding is part of both views (BU-03). |
| FD-15 | Feedings sync like the other records of the beekeeping file ([sync](sync.md)), from sync format 26; a file of format 25 is read as having no feedings and no feeding templates. A feeding of a colony that arrives deleted is deleted with it (SY-15). Feedings dated before the previous calendar year are kept in the year files like the inspections (SY-22). |
| FD-16 | Reading and writing feedings adds their changes to the error trail without content (error log); the new table is in `RecordChangeTrail.TABLES`; a product, an amount or a note is never part of a message. |

## Changed Criteria
- HM-42, HM-45: the colony history and "Recent" also list the feedings (FD-09).
- HM-44: the actions are "Record inspection", below it "Combs and boxes" and "Treatment", below them "Feeding" and "Task", and below them "Removal" when the hive type allows removals (FD-03).
- TP-01: a template has one of four kinds (FD-12).
- SY-22: the year files also hold the feedings (FD-15).

## Out of Scope
- Booking the feed out of the stock (material and stock, EXT-12), see [open questions](../08-delivery/open-questions.md#feeding-m35)
- Feeding the selected colonies without a template; the template of FD-12 does it
- Proof for the honey quality mark that the yield was not raised by feeding (honey quality)
- Totals of all colonies of an apiary or an operation, and an export of the feedings (evaluations)
- A bee year that starts in the late summer; the totals follow the calendar year
