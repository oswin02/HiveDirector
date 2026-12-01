# Feature – Calendar

As of: 2026-11-27. Status: binding, confirmed by the owner on 2026-11-27 ([ADR 0098](../07-decisions/0098-calendar-shows-events-and-due-items-beside-the-tasks.md)). Taken up from the backlog (EXT-04) for milestone M37. Decisions of the owner on 2026-11-27: the calendar adds events of their own and shows them together with what is due; it does not replace the tasks or the due overview; there is no export to the system calendar; the calendar is the second view of the area "Due".

Up to now the app knows only what is due: the next inspections, the ends of withdrawal periods, the open out-winterings and the tasks ([reminders](reminders.md), [working at the apiary](working-at-the-apiary.md)). A beekeeper also has dates that are not work to tick off: the meeting of the association, the migration to the chestnut, the day the queens go to the mating station. These become events, a record of their own. The calendar shows them in a month and an agenda view together with the due items, which stay calculated as before. Fields: [data model](../03-domain/data-model.md#calendarevent). Everything here belongs to the beekeeping and stays free ([ADR 0036](../07-decisions/0036-business-area-is-premium.md)).

## User Stories
- As a beekeeper, I enter the meeting of the association on 12 March at 20:00 and see it in the calendar.
- As a beekeeper, I enter the migration to the chestnut from 10 to 30 June for an apiary.
- As a beekeeper, I see in one month what is planned and what is due, and plan my weeks by it.
- As a beekeeper, I am reminded in the morning that an event is today.

## Acceptance Criteria

### Events
| ID | Criterion |
|---|---|
| CA-01 | An event has a title (required, up to 60 characters), a start date (required, in the past or the future), an end date (optional, not before the start date and at most 366 days after it), a start time (optional), at most one of an apiary and a colony (optional), and notes. An event without a title or with an end date before the start date is not saved and the form says so. |
| CA-02 | The "+" in the top bar of the calendar (LF-12) opens the form for a new event, with the selected day (CA-07) or else today as start date. Tapping an event opens the same form with its values; saving increases its `version`, "Delete" deletes it after a confirmation (LF-13). |
| CA-03 | Deleting a colony deletes its events with it (HM-25). An event whose apiary is deleted is kept and shows no apiary. |
| CA-04 | An event is no task: it has no person and cannot be marked done, and it is not shown in the due overview (RM-37). |
| CA-05 | On a day on which events start, the daily notification (LO-11) also counts them, e.g. "Today: 34 inspections at 3 apiaries, 1 event". A day with only events also gets the notification; tapping it then opens the calendar on today, otherwise the due overview. The time of the notification stays the reminder time, also for an event with a start time. |

### Navigation and Views
| ID | Criterion |
|---|---|
| CA-06 | The area "Due" has the switch "Overview \| Calendar" at the top. "Overview" is the due overview, "Calendar" the calendar. Each switch keeps its own history; the app opens "Due" on the switch used last, a device setting, and on "Overview" the first time (LO-16). |
| CA-07 | The calendar has the views "Month" and "Agenda", switched with a symbol in the top bar; the view used last is a device setting, "Month" the first time. A "Today" symbol in the top bar goes to the month of today and selects today. |
| CA-08 | "Month" shows the period row "‹ Previous", month and year, "Next ›" (LF-26); unlike other period rows, "Next" is never disabled, because the calendar looks ahead. Below it a grid of the weeks, Monday first, with today marked and the selected day highlighted. A day with entries shows up to three dots in the colour of their kind (event, inspection, withdrawal end, out-wintering, task) and a "+" when there are more kinds. Below the grid the entries of the selected day are listed (CA-10); the calendar opens on today. Tapping a day selects it. |
| CA-09 | "Agenda" lists the entries from today on, one heading per day that has entries ("Mon, 30 November"), up to 365 days ahead. Overdue items (CA-11) stand under today. The list builds only its visible rows. Earlier days are reached in "Month". |
| CA-19 | *Added 2026-12-01 ([ADR 0108](../07-decisions/0108-swipe-changes-the-month-of-the-calendar.md)):* In "Month", swiping sideways anywhere below the top bar changes the month: to the left to the next one, to the right to the previous one, with the same selected day as "Next ›" and "‹ Previous" (CA-08). A short or a vertical movement changes nothing, a swipe selects no day, and "Agenda" does not react to it. |

### Entries
| ID | Criterion |
|---|---|
| CA-10 | The calendar shows, each on its date: every event on every day from its start to its end date, with its start time when it has one, its title and its apiary or colony; the next inspection of every active colony (RM-37); the end of every withdrawal period not yet ended (RM-37); the open out-winterings on 1 March (RM-40); the open tasks on their due date (WA-03). Done tasks are not shown. Due items are calculated as for the due overview; the calendar stores nothing but the events. |
| CA-11 | An inspection, out-wintering or task whose date is before today is shown on today as overdue, with its date, not on its past day; a withdrawal period that has ended is not shown. Events of past days stay on their days. |
| CA-12 | Within a day the events with a start time come first, by time, then the events without a time by title, then the due items in the order of the due overview. Due items of one kind on the same day at the same apiary are one row as in LO-09 (the apiary, the number of colonies, the kind); tasks are grouped by WA-17. |
| CA-13 | Tapping an entry does what it does in the due overview: an inspection opens its colony, a withdrawal end its treatment, an out-wintering the form of its breeding assessment (RM-40), a task its task, a grouped row lists its colonies or tasks. Tapping an event opens it (CA-02). |
| CA-14 | The choices of the due overview apply to the calendar too: the filter by apiary (LO-10), "Only mine" (WA-04) and switching inspection reminders off (RM-44). The filter by apiary also hides the events of other apiaries and of colonies at other apiaries; events without apiary and colony are always shown, also with "Only mine". |
| CA-15 | With the reference data a month and the agenda are built in less than 300 ms in a JVM test, never on the main thread (LO-01). |

### Views, Sync and Error Log
| ID | Criterion |
|---|---|
| CA-16 | The calendar and the events are part of both views (BU-03). |
| CA-17 | Events sync like the other records of the beekeeping file ([sync](sync.md)), from sync format 27; a file of format 26 is read as having no events. An event of a colony that arrives deleted is deleted with it (SY-15). Events always stay in the main file, not in the year files (SY-22). |
| CA-18 | Reading and writing events adds their changes to the error trail without content (error log); the new table is in `RecordChangeTrail.TABLES`; a title, a note, a date or a time of an event is never part of a message. |

## Changed Criteria
- LO-05, LO-16: the area "Due" has the switch "Overview \| Calendar" and opens on the switch used last (CA-06).
- LO-11, RM-38: the daily notification also counts the events that start that day and is also shown on a day with only events (CA-05).
- LF-26: the period row of the calendar never disables "Next" (CA-08).

## Out of Scope
- Export to or import from the system calendar or an iCal file, see [open questions](../08-delivery/open-questions.md#ext-04-calendar)
- Repeating events, e.g. the meeting every first Monday
- A notification at the start time of an event, or a reminder some days before it
- A person or several people on an event, and an invitation
- Inspections, treatments and other records already done shown in the calendar
- A week view and a widget on the home screen
