package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class NotificationPlanTest {

    private val zone = ZoneId.of("Europe/Rome")
    private val eight = LocalTime.of(8, 0)
    private val linde = Colony(testMeta(), name = "Linde")

    private fun task(due: String) = Task(testMeta(), null, LocalDate.parse(due), "Füttern")

    private fun inspectionDue(date: String) = DueItem.InspectionDue(linde, LocalDate.parse(date))

    private fun at(text: String): Instant = java.time.LocalDateTime.parse(text).atZone(zone).toInstant()

    @Test
    fun `RM-31 the alarm rings at the reminder time on the next day with something due`() {
        val items = listOf(inspectionDue("2026-06-20"), DueItem.TaskDue(task("2026-06-18"), null))

        assertEquals(at("2026-06-18T08:00"), NotificationPlan.nextAlarm(items, eight, at("2026-06-15T12:00"), zone))
        assertEquals(at("2026-06-18T19:30"), NotificationPlan.nextAlarm(items, LocalTime.of(19, 30), at("2026-06-15T12:00"), zone))
    }

    @Test
    fun `RM-38 the items of a day are all shown at once`() {
        val first = inspectionDue("2026-06-18")
        val second = DueItem.TaskDue(task("2026-06-18"), null)

        assertEquals(listOf(first, second), NotificationPlan.dueOn(listOf(first, inspectionDue("2026-06-19"), second), LocalDate.parse("2026-06-18")))
    }

    @Test
    fun `RM-39 overdue items and today's items after the reminder time are not notified afterwards`() {
        val items = listOf(inspectionDue("2026-06-10"), inspectionDue("2026-06-15"), inspectionDue("2026-06-17"))

        assertEquals(at("2026-06-15T08:00"), NotificationPlan.nextAlarm(items, eight, at("2026-06-15T07:59"), zone))
        assertEquals(at("2026-06-17T08:00"), NotificationPlan.nextAlarm(items, eight, at("2026-06-15T08:00"), zone))
        assertNull(NotificationPlan.nextAlarm(items.take(2), eight, at("2026-06-15T09:00"), zone))
    }

    private fun event(start: String, end: String? = null, title: String = "Treffen") =
        CalendarEvent(testMeta(), title, LocalDate.parse(start), end?.let(LocalDate::parse))

    @Test
    fun `CA-05 a day on which an event starts rings the alarm too, also without anything due`() {
        val events = listOf(event("2026-06-17"))

        assertEquals(at("2026-06-17T08:00"), NotificationPlan.nextAlarm(emptyList(), eight, at("2026-06-15T12:00"), zone, events))
        assertEquals(at("2026-06-16T08:00"), NotificationPlan.nextAlarm(listOf(inspectionDue("2026-06-16")), eight, at("2026-06-15T12:00"), zone, events))
    }

    @Test
    fun `CA-05 the time of the alarm stays the reminder time, also for an event with a start time`() {
        val timed = CalendarEvent(testMeta(), "Abend", LocalDate.parse("2026-06-17"), startTime = LocalTime.of(20, 0))

        assertEquals(at("2026-06-17T08:00"), NotificationPlan.nextAlarm(emptyList(), eight, at("2026-06-15T12:00"), zone, listOf(timed)))
    }

    @Test
    fun `CA-05 only the events that start on the day are counted, not those that run on`() {
        val starting = event("2026-06-18", "2026-06-20")
        val running = event("2026-06-17", "2026-06-20")

        assertEquals(listOf(starting), NotificationPlan.eventsOn(listOf(starting, running, event("2026-06-19")), LocalDate.parse("2026-06-18")))
        assertEquals(emptyList<CalendarEvent>(), NotificationPlan.eventsOn(listOf(running), LocalDate.parse("2026-06-18")))
    }

    @Test
    fun `CA-05 a day with only events opens the calendar, otherwise the due overview`() {
        val day = LocalDate.parse("2026-06-18")

        assertEquals(true, NotificationPlan.opensCalendar(emptyList(), listOf(event("2026-06-18")), day))
        assertEquals(false, NotificationPlan.opensCalendar(listOf(inspectionDue("2026-06-18")), listOf(event("2026-06-18")), day))
        assertEquals(false, NotificationPlan.opensCalendar(listOf(inspectionDue("2026-06-18")), emptyList(), day))
    }
}
