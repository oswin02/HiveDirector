# 0098 – Calendar Shows Events and Due Items beside the Tasks

Date: 2026-11-27. Status: accepted.

## Context
The backlog wants a general calendar (EXT-04) for dates of the operation such as association meetings, migrations and queen rearing, together with the existing due dates. Open were whether the calendar replaces, extends or only displays the tasks and the due overview, and whether it exports to the system calendar ([open questions](../08-delivery/open-questions.md#ext-04-calendar)). The tasks ([ADR 0035](0035-reminders-become-tasks.md)) and the due overview with its grouping by apiary (LO-09) work and are used every day.

## Decision
- An event is a record of its own (`CalendarEvent`): title, start date, optional end date and start time, at most one of an apiary and a colony, notes. It has no person and no done state.
- The calendar shows the events together with the due items, which stay calculated and are not stored again: next inspections, withdrawal ends, open out-winterings and open tasks.
- The tasks and the due overview stay as they are. The calendar is the second view of the area "Due", reached with the switch "Overview | Calendar", like "Colonies | Apiaries" in "Bees".
- Events have no notification of their own; they are counted in the one daily notification ([ADR 0022](0022-one-daily-alarm.md)).
- No export to the system calendar.

## Alternatives
- **Tasks with a time and a range instead of events:** one record for everything with a date, but a meeting would need a "done" and would fill the due overview and the list of done tasks. Rejected.
- **The calendar replaces the due overview:** one screen less, but the grouped list by overdue, this week and later is what a large operation works through in the morning (LO-09). Rejected.
- **Export as an iCal file or writing to the Android calendar:** events would show in the calendar of the phone, but writing needs a calendar permission, keeping both in step needs rules of its own, and the due items change with every inspection. Rejected for M37; can follow when asked for.
- **A notification at the start time of an event:** more precise, but needs an alarm per event next to the one daily alarm. Rejected.
- **The calendar as an area of its own in the bottom bar:** quicker to reach, but the bar has five areas already (LO-05). Rejected.

## Consequences
- A new table (database version 27) and a new array `calendarEvents` in the main sync file (format 27); events are not split into the year files.
- The area "Due" gets a switch with its own history and a device setting for the switch used last (LO-05, LO-16).
- The daily notification counts events and is also shown on a day with only events (LO-11, RM-38).
- The calendar reuses the calculation of the due overview, so both always show the same due items.
