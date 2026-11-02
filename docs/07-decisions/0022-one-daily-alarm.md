# 0022 – One Daily Alarm, One Notification per Due Item

Date: 2026-11-01. Status: accepted.

## Context
Notifications are scheduled locally (RM-30) at the time of day from the settings (RM-31). Due items are calculated, never stored (RM-05, RM-12): inspection due dates change with every inspection, every interval change and every season change, withdrawal ends with every treatment change. After every change and every sync all notifications are rescheduled (RM-35). Tapping a notification opens the related colony or reminder (RM-36). Android limits the number of alarms an app may hold, and exact alarms need a permission (RM-32).

## Decision
The app keeps exactly one exact alarm: the reminder time on the next day on which anything is due. When it fires, the app calculates the items due that day from the current data and shows one notification per item, then sets the alarm for the next such day. Rescheduling replaces the single alarm. Items whose day and time have passed (phone switched off, permission missing) are not notified afterwards; they show as overdue in the due overview (RM-37).

## Alternatives
- **One alarm per due item:** simple to map to a notification, but the number of alarms grows with the number of colonies, and every change cancels and sets many alarms. Rejected.
- **One summary notification per day:** fewest notifications, but a tap cannot open one colony or reminder (RM-36). Rejected.
- **WorkManager periodic work:** no exact-alarm permission, but the time of day is not kept (delays of hours). Rejected for the notifications; the due overview inside the app covers the case without the permission (RM-32).

## Consequences
- Rescheduling is cheap and always derived from the current data; a stale alarm only leads to a check that finds nothing due.
- The items of a day are calculated when the alarm fires, so changes made after the last reschedule are still respected.
- Missed days are not caught up; the due overview is the place to see everything overdue.
- Changed on 2026-11-02: the alarm shows one notification that sums up the day's items instead of one per item, because a large operation would get dozens a day (LO-11, [large operations](../02-features/large-operations.md)).
