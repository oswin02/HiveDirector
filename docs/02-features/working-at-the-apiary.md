# Feature – Working at the Apiary

As of: 2026-11-20. Status: binding. Agreed with the project owner on 2026-11-02 for milestone M13, together with [large operations](large-operations.md) (M12). Version 0.11 was already released, so the database (versions 3 and 4) and the sync file (format 3) convert its records.

A professional operation works by apiary: a team drives out, goes through 20 to 40 colonies one after another, treats the whole apiary, and migrates hives to a crop and back. Up to 0.10 every colony had to be found and opened on its own, every treatment was one form per colony, a hive's apiary was only its current value, and nobody knew who did what. This spec adds people, tasks, an overview of what was inspected today, actions for many colonies and migration with a history of apiaries. Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper at an apiary, I open the colonies in the order I choose and see which ones I have not inspected today.
- As a beekeeper, I record the oxalic acid treatment of a whole apiary once, and every colony gets its own record.
- As a migratory beekeeper, I move a whole apiary or some of its hives to a crop and back, and later know where each colony stood when.
- As the head of an operation, I give tasks to my staff, and everyone sees who inspected or treated a colony.
- As a beekeeper, I see a task given to a whole apiary as one entry, and the Due tab does not fill up with tasks done long ago.
- As a beekeeper arriving at an apiary, I see what is still to be done there, such as mowing or repairing the fence, and note new work for the apiary right there.

## Acceptance Criteria
### People
| ID | Criterion |
|---|---|
| WA-01 | People are synced records with a name, not accounts. Under "More" → "People" they are added and renamed; a person no longer working in the operation is marked inactive and offered no more, but stays on the records. |
| WA-02 | A device remembers which person uses it ("This is me"); the choice is device-local and not part of Android's backup. New inspections, treatments and tasks get that person, which can be changed per record. Histories show the person next to the date. |

### Tasks
| ID | Criterion |
|---|---|
| WA-03 | Reminders become tasks ([ADR 0035](../07-decisions/0035-reminders-become-tasks.md)): a task has a title and a due date, optionally an apiary or a colony, a person in charge and notes, and is open or done. Everything RM-20, RM-21 and the due overview say about reminders applies to tasks. *Changed 2026-11-08:* a task may name a honey container instead (HV-30); it names at most one of colony, apiary and container ([ADR 0064](../07-decisions/0064-tasks-of-apiaries-and-containers.md)). |
| WA-04 | The due overview and the daily notification (LO-11) can be limited on a device to "Mine": the tasks of the device's person and the tasks without a person; inspections due and withdrawal ends are always shown. The choice is device-local. |
| WA-16 | Below the due items, the due overview shows the tasks done in the last 14 days (or the number of days set in the display period, RM-46), counted by the day of their `doneAt`, the most recently done first. "Show all done" opens the list of all done tasks, the most recently done first. In both, a task can be opened or marked open again. This limits the list of done tasks of RM-21 ([ADR 0041](../07-decisions/0041-recent-entries-first.md)). |
| WA-17 | Tasks with a colony that have the same title, due date, person in charge and state, whose colonies stand at the same apiary, and, when done, were done on the same day, are one row in the due overview and in the list of done tasks: the title, the apiary, the number of colonies and the date. Tapping the row shows these tasks; there each can be opened and marked done or open, or all at once. A task without such partners stays a single row, as do tasks with an apiary and tasks without a colony. |
| WA-21 | *Added 2026-11-08 ([ADR 0064](../07-decisions/0064-tasks-of-apiaries-and-containers.md)):* The colony list of an apiary shows the open tasks that name this apiary above the colonies, the earliest due first, each with its title, due date, marked when overdue, and person in charge; tapping one opens it. The tasks of its colonies are not shown there; they are on the colonies (HM-41). Without open tasks of the apiary nothing is shown. |
| WA-22 | *Added 2026-11-08:* The menu of the colony list of an apiary offers "Add task": the task form (RM-20) with this apiary already chosen; it can be changed there. |
| WA-23 | *Added 2026-11-20:* The task form (RM-20) asks first what the task is about: a field "About" with "Nothing", "Colony", "Apiary" and "Honey container", and shows only the one picker of the chosen kind. An existing task, and a task added at a colony, an apiary or a container (WA-22, HV-31), opens with its kind chosen. Changing the kind clears the earlier choice. A kind chosen without a pick is not saved; the picker shows an error. |

### Inspected Today
Replaces the rounds of 2026-11-02 ([ADR 0053](../07-decisions/0053-inspections-in-the-beekeepers-order-instead-of-a-round.md)): the order of the inspections is the beekeeper's.

| ID | Criterion |
|---|---|
| WA-05 | A colony counts as inspected today when it has an inspection dated today that is not deleted; its card shows "Inspected today". An inspection recorded anywhere counts, not only one recorded from the list. |
| WA-06 | The colony list of an apiary shows "7 of 24 inspected today": the active colonies of the apiary with an inspection today out of all its active colonies. Without active colonies nothing is shown. |
| WA-07 | The colony list of an apiary offers the filter "Open today" beside "Active" and "All": the active colonies without an inspection today. The filter is not offered for the list of all colonies. |
| WA-18 | There is no fixed order. The colony list has no "Start round"; the beekeeper opens colonies by tapping, by scanning or by selecting, and saving an inspection returns to the list. Scanning works as everywhere else. |

### Actions for Many Colonies
| ID | Criterion |
|---|---|
| WA-08 | At an apiary, the beekeeper selects colonies: all active ones at once, by tapping, or by scanning hive after hive. Each scan adds the colony and confirms it with a short vibration and tone (the tone follows the media volume and stays off when the phone is silent or set to vibrate; *changed 2026-12-15, [ADR 0121](../07-decisions/0121-scan-tone-on-the-media-volume.md)*); a hive without a colony or of another apiary shows a notice and scanning goes on. Hives of other apiaries are scanned to move them to this apiary with WA-20. |
| WA-09 | For the selected colonies, one form records a treatment: one treatment per colony with the same product, dose, dates and withdrawal days. The withdrawal days are entered once and never pre-filled (RM-11). A summary says how many treatments were saved. |
| WA-10 | For the selected colonies, one form creates a task per colony, with the same title, due date and person. |

### Selecting in the List of All Colonies
| ID | Criterion |
|---|---|
| WA-19 | In the colony list of the area "Colonies", colonies are selected as at an apiary (WA-08, LF-19): a long press starts selecting, a tap selects, and "Select all shown" in the menu selects the active colonies the list shows with its search and filters. The actions of WA-09, WA-10, TP-20 and WA-12 work for the colonies of several apiaries. "Select by scan" and "Scan with template" are offered only at an apiary. |

### Migration
| ID | Criterion |
|---|---|
| WA-11 | Every hive has a history of apiaries ([ADR 0037](../07-decisions/0037-hive-apiary-history.md)): stays with a start date and, once it left, an end date. Stays of one hive do not overlap; they may share only the day of the move. The hive's current apiary is the one of its open stay. The hive shows its history. |
| WA-12 | "Migrate" moves a whole apiary (all its hives) or the selected hives (WA-08), with their colonies, to an existing or a new apiary on a date that is not in the future: every hive's stay ends that day and a new one starts at the target. Either all chosen hives move or none. |
| WA-13 | Changing the apiary of a single hive is a migration of that hive with a date, not an edit of a field. |
| WA-14 | Inspections, treatments and harvest entries with a colony show the apiary where the colony's hive stood on their date; it is calculated from the placements and the stays, not stored. |
| WA-15 | When the hives chosen for a migration all came to their apiary from the same apiary on the same day, the target is offered as "back to <apiary>". |
| WA-20 | *Added 2026-11-07 ([ADR 0063](../07-decisions/0063-scan-hives-to-the-target-apiary.md)); changed 2026-11-20 ([ADR 0080](../07-decisions/0080-move-and-set-up-hives-at-once-when-scanned.md)):* The menu of an apiary offers "Move hives here by scan". Each scanned hive takes effect at once and is confirmed with a short vibration and tone: a hive of another apiary or without an apiary moves to this apiary from today with its colony, as in WA-12; a label no hive was created for creates the hive with the number, UUID and type of the code (QR-39) and a colony without name or other fields, placed from today at this apiary, in one transaction as in QR-27. The numbers of hives moved and created are shown. A hive of this apiary, a deleted hive, a number taken by another hive (QR-25), a container code and a code in another format show a notice, and scanning goes on; a hive scanned again in the same run counts once and shows nothing. "Done" shows a summary of the hives moved and created; closing it returns to the colony list of the apiary. Previously the scan only collected the hives and "Done" opened the migration. |

## Changed Criteria
- HM-03: deleting an apiary closes the open stays of its hives on that day; the hives keep their history (WA-11).
- RM-20, RM-21: reminders are tasks (WA-03).
- WA-03: a task may name a honey container instead of a colony or an apiary (HV-30).
- RM-20, WA-03, HV-30: the task form chooses what the task is about first (WA-23).
- The data model replaces `Hive.apiaryId` with stays and `Reminder` with `Task` (see [data model](../03-domain/data-model.md#history-of-the-model)).

## Out of Scope
- Templates and quick actions; they come with M17 ([templates and quick actions](templates-and-quick-actions.md)); batch scanning to select colonies is part of WA-08
- Working hours and trips of people (EXT-01, EXT-02, business area)
- Presets for inspections such as "all normal"; inspection templates come with M17 (TP-04)
- Rights per person; everyone with the shared folder may change all beekeeping data
