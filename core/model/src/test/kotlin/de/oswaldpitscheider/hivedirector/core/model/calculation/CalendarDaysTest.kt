package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// CA-08 to CA-12, CA-14: what the calendar shows on which day.
class CalendarDaysTest {

    private val today = LocalDate.of(2026, 6, 15)
    private val range = LocalDate.of(2026, 6, 1)..LocalDate.of(2026, 6, 30)
    private val linde = Colony(testMeta(), name = "Linde", inspectionIntervalDays = 7)
    private val akazie = Colony(testMeta(), name = "Akazie", inspectionIntervalDays = 7)
    private val tanne = Colony(testMeta(), name = "Tanne", inspectionIntervalDays = 7)
    private val apiaryA = UUID(1, 1)
    private val apiaryB = UUID(1, 2)
    private val apiaryOf = mapOf(linde.meta.id to apiaryA, akazie.meta.id to apiaryA, tanne.meta.id to apiaryB)

    private fun day(d: Int) = LocalDate.of(2026, 6, d)

    private fun event(title: String, start: LocalDate, end: LocalDate? = null, time: LocalTime? = null, apiaryId: UUID? = null, colonyId: UUID? = null) =
        CalendarEvent(testMeta(), title, start, end, time, apiaryId, colonyId)

    private fun inspection(colony: Colony, date: LocalDate) = DueItem.InspectionDue(colony, date)

    private fun task(title: String, due: LocalDate, colony: Colony? = null, apiaryId: UUID? = null) =
        DueItem.TaskDue(Task(testMeta(), colony?.meta?.id, due, title, apiaryId = apiaryId), colony)

    private fun withdrawal(colony: Colony, date: LocalDate) =
        DueItem.WithdrawalEnds(Treatment(testMeta(), colony.meta.id, date.minusDays(10), product = "Oxalsäure", withdrawalDays = 10), colony, date)

    private fun entries(
        events: List<CalendarEvent> = emptyList(),
        due: List<DueItem> = emptyList(),
        apiaryId: UUID? = null,
        range: ClosedRange<LocalDate> = this.range,
    ) = CalendarDays.entries(range, events, due, apiaryOf, today, apiaryId)

    private fun titles(list: List<CalendarEntry>?) = list.orEmpty().map {
        when (it) {
            is CalendarEntry.Event -> "E:" + it.event.title
            is CalendarEntry.Due -> it.kind.name + ":" + it.items.size
        }
    }

    @Test
    fun `CA-10 an event stands on every day from its start to its end date`() {
        val result = entries(events = listOf(event("Wanderung", day(10), day(12))))

        assertEquals(listOf(day(10), day(11), day(12)), result.keys.toList())
        assertEquals(listOf("E:Wanderung"), titles(result[day(11)]))
    }

    @Test
    fun `CA-10 an event that began before the range shows in the range, one beyond it does not`() {
        val result = entries(
            events = listOf(event("Lang", LocalDate.of(2026, 5, 28), day(2)), event("Später", LocalDate.of(2026, 7, 2))),
        )

        assertEquals(listOf(day(1), day(2)), result.keys.toList())
    }

    @Test
    fun `CA-10 due items stand on their dates, a done task and nothing else is not part of the list`() {
        val result = entries(due = listOf(inspection(linde, day(20)), withdrawal(akazie, day(22)), task("Honigraum", day(25), linde)))

        assertEquals(mapOf(day(20) to listOf("INSPECTION:1"), day(22) to listOf("WITHDRAWAL:1"), day(25) to listOf("TASK:1")), result.mapValues { titles(it.value) })
    }

    @Test
    fun `CA-10 an open out-wintering stands on 1 March`() {
        val assessment = BreedingAssessment(testMeta(), linde.meta.id, 2026, winteringIn = 7)
        val march = LocalDate.of(2027, 3, 1)

        val result = entries(due = listOf(DueItem.OutWinteringOpen(assessment, linde)), range = march..march)

        assertEquals(listOf("OUT_WINTERING:1"), titles(result[march]))
    }

    @Test
    fun `CA-11 an overdue inspection, out-wintering and task are shown on today with their date, not on their past day`() {
        val assessment = BreedingAssessment(testMeta(), linde.meta.id, 2024, winteringIn = 7)
        val result = entries(
            due = listOf(inspection(linde, day(3)), DueItem.OutWinteringOpen(assessment, tanne), task("Alt", day(5), akazie)),
        )

        assertEquals(listOf(today), result.keys.toList())
        val shown = result.getValue(today).filterIsInstance<CalendarEntry.Due>()
        assertEquals(listOf(true, true, true), shown.map { it.overdue })
        assertEquals(listOf(day(3)), shown.first { it.kind == CalendarKind.INSPECTION }.items.map { it.date })
    }

    @Test
    fun `CA-11 a withdrawal period that has ended is not shown, events of past days stay on their days`() {
        val result = entries(due = listOf(withdrawal(linde, day(10))), events = listOf(event("Vorbei", day(2))))

        assertEquals(listOf(day(2)), result.keys.toList())
    }

    @Test
    fun `CA-11 an item of today is not overdue`() {
        val shown = entries(due = listOf(inspection(linde, today))).getValue(today).single() as CalendarEntry.Due

        assertFalse(shown.overdue)
    }

    @Test
    fun `CA-12 within a day events with a time come first by time, then events by title, then the due items`() {
        val result = entries(
            events = listOf(
                event("Zeta", day(20)),
                event("Spät", day(20), time = LocalTime.of(20, 0)),
                event("Alpha", day(20)),
                event("Früh", day(20), time = LocalTime.of(8, 30)),
            ),
            due = listOf(inspection(linde, day(20))),
        )

        assertEquals(listOf("E:Früh", "E:Spät", "E:Alpha", "E:Zeta", "INSPECTION:1"), titles(result[day(20)]))
    }

    @Test
    fun `CA-12 due items follow the order of the due overview, overdue ones before those of today`() {
        val due = listOf(inspection(linde, day(3)), inspection(akazie, today), task("Honigraum", today, tanne))

        val shown = entries(due = due).getValue(today)

        assertEquals(listOf("INSPECTION:2", "TASK:1"), titles(shown))
    }

    @Test
    fun `CA-12 the inspections of one apiary on one day are one row with the number of colonies, other apiaries stay apart`() {
        val shown = entries(due = listOf(inspection(linde, day(20)), inspection(tanne, day(20)), inspection(akazie, day(20)))).getValue(day(20))

        assertEquals(listOf("INSPECTION:2", "INSPECTION:1"), titles(shown))
        val group = shown.first() as CalendarEntry.Due
        assertEquals(apiaryA, group.apiaryId)
        assertEquals(setOf(linde.meta.id, akazie.meta.id), group.items.map { it.colony!!.meta.id }.toSet())
    }

    @Test
    fun `CA-12 tasks with one title, date and apiary of several colonies are one row, WA-17`() {
        val shown = entries(due = listOf(task("Füttern", day(20), linde), task("Füttern", day(20), akazie), task("Füttern", day(20), tanne))).getValue(day(20))

        assertEquals(listOf("TASK:2", "TASK:1"), titles(shown))
    }

    @Test
    fun `CA-14 the apiary filter keeps what is at the apiary and events of no apiary and no colony`() {
        val events = listOf(
            event("Frei", day(20)),
            event("Bei A", day(20), apiaryId = apiaryA),
            event("Bei B", day(20), apiaryId = apiaryB),
            event("Volk A", day(20), colonyId = linde.meta.id),
            event("Volk B", day(20), colonyId = tanne.meta.id),
        )
        val due = listOf(inspection(linde, day(20)), inspection(tanne, day(20)), task("Zaun", day(20), apiaryId = apiaryB), withdrawal(tanne, day(21)))

        val result = entries(events = events, due = due, apiaryId = apiaryA)

        assertEquals(listOf("E:Bei A", "E:Frei", "E:Volk A", "INSPECTION:1"), titles(result[day(20)]))
        assertTrue(day(21) !in result)
    }

    @Test
    fun `CA-08 a day shows up to three dots in the colour of the kinds and a plus when there are more kinds`() {
        val three = entries(events = listOf(event("E", day(20))), due = listOf(inspection(linde, day(20)), task("T", day(20), linde))).getValue(day(20))
        val four = entries(
            events = listOf(event("E", day(20))),
            due = listOf(inspection(linde, day(20)), withdrawal(akazie, day(20)), task("T", day(20), linde)),
        ).getValue(day(20))

        assertEquals(CalendarDots(listOf(CalendarKind.EVENT, CalendarKind.INSPECTION, CalendarKind.TASK), more = false), CalendarDays.dots(three))
        assertEquals(CalendarDots(listOf(CalendarKind.EVENT, CalendarKind.INSPECTION, CalendarKind.WITHDRAWAL), more = true), CalendarDays.dots(four))
    }

    @Test
    fun `CA-09 only the days from today on are asked for by the agenda, up to 365 days ahead`() {
        val agenda = CalendarDays.agendaRange(today)

        assertEquals(today, agenda.start)
        assertEquals(today.plusDays(365), agenda.endInclusive)
    }
}
