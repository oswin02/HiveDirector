# 0035 – Reminders Become Tasks

Date: 2026-11-02. Status: accepted. Changes RM-20 and RM-21.

## Context
A reminder has a title, a due date and optionally a colony. The owner wants tasks for staff, e.g. "inspect apiary 34, Hans, Tuesday". Both are "something to do by a date"; as two concepts they would share most fields and both appear in the due overview.

## Decision
Reminders become tasks (WA-03): a task has a title and a due date, optionally an apiary or a colony, a person in charge and notes, and is open or done. The due overview and the daily notification can be limited to the device's person and unassigned tasks (WA-04). The record kind in the data model and the sync file is `Task`, replacing `Reminder`.

## Alternatives
- **Keep reminders and add tasks as a business module:** two lists of things to do, and staff tasks behind the premium subscription although they are beekeeping work. Rejected.

## Consequences
- The data model and sync format 2 have `Task` instead of `Reminder`; texts say "task" instead of "reminder".
- Tasks are part of the beekeeping area and free ([ADR 0036](0036-business-area-is-premium.md)).
