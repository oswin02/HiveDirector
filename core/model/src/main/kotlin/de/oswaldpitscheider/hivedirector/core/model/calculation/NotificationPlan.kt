package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** When the single daily alarm rings and what it shows (ADR 0022). */
object NotificationPlan {
    /**
     * The reminder [time] on the first day with something due whose time is still ahead of [now] (RM-31).
     * Overdue days and today after the reminder time are skipped: missed notifications are not caught up (RM-39).
     */
    fun nextAlarm(items: List<DueItem>, time: LocalTime, now: Instant, zone: ZoneId): Instant? =
        items.map { it.date }.distinct().sorted()
            .map { it.atTime(time).atZone(zone).toInstant() }
            .firstOrNull { it > now }

    /** The items shown as notifications when the alarm of [day] rings, one per item (RM-38). */
    fun dueOn(items: List<DueItem>, day: LocalDate): List<DueItem> = items.filter { it.date == day }
}
