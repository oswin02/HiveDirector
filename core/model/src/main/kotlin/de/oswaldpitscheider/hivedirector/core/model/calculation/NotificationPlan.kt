package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** When the single daily alarm rings and what it shows (ADR 0022). */
object NotificationPlan {
    /**
     * The reminder [time] on the first day with something due whose time is still ahead of [now] (RM-31).
     * CA-05: a day on which an event starts has the alarm too, at the reminder time whatever the start time of the event.
     * Overdue days and today after the reminder time are skipped: missed notifications are not caught up (RM-39).
     */
    fun nextAlarm(items: List<DueItem>, time: LocalTime, now: Instant, zone: ZoneId, events: List<CalendarEvent> = emptyList()): Instant? =
        (items.map { it.date } + events.map { it.startDate }).distinct().sorted()
            .map { it.atTime(time).atZone(zone).toInstant() }
            .firstOrNull { it > now }

    /** The items shown as notifications when the alarm of [day] rings, one per item (RM-38). */
    fun dueOn(items: List<DueItem>, day: LocalDate): List<DueItem> = items.filter { it.date == day }

    /** CA-05: the events that start on [day]; an event that runs on from an earlier day is not counted again. */
    fun eventsOn(events: List<CalendarEvent>, day: LocalDate): List<CalendarEvent> = events.filter { it.startDate == day }

    /** CA-05: tapping the notification of a day with only events opens the calendar, otherwise the due overview. */
    fun opensCalendar(dueToday: List<DueItem>, eventsToday: List<CalendarEvent>, day: LocalDate): Boolean =
        dueOn(dueToday, day).isEmpty() && eventsToday.any { it.startDate == day }
}
