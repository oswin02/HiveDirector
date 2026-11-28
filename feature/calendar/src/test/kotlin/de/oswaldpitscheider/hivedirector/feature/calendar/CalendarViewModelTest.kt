package de.oswaldpitscheider.hivedirector.feature.calendar

import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.CalendarFocus
import de.oswaldpitscheider.hivedirector.core.model.DueFilter
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarKind
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.assessment
import de.oswaldpitscheider.hivedirector.core.testing.calendarEvent
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.task
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

// CA-02, CA-07 to CA-15: the calendar screen's state.
class CalendarViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val today = LocalDate.parse("2026-10-31")
    private val colonies = FakeColonyRepository()
    private val inspections = FakeInspectionRepository()
    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val assessments = FakeBreedingAssessmentRepository()
    private val events = FakeCalendarEventRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val filter = DueFilter()
    private val focus = CalendarFocus()
    private val computation = RecordingDispatcher()
    private val linde = colony("Linde").copy(inspectionIntervalDays = 7)
    private val akazie = colony("Akazie").copy(inspectionIntervalDays = 7)

    init {
        colonies.colonies.value = listOf(linde, akazie)
    }

    private fun calendar() = CalendarViewModel(
        DueItemsSource(colonies, inspections, treatments, tasks, settings, hives, assessments, FakeViewMode(), computation),
        events, apiaries, persons, settings, filter, focus, TEST_CLOCK, TEST_ZONE, computation,
    )

    @Test
    fun `CA-08 the calendar opens on the month of today with today selected`() {
        val state = calendar().state.value

        assertEquals(YearMonth.of(2026, 10), state.month)
        assertEquals(today, state.selectedDay)
        assertEquals(today, state.today)
        assertFalse(state.loading)
    }

    @Test
    fun `CA-08 the grid shows the weeks of the month, Monday first, with the dots of every day`() {
        events.events.value = listOf(calendarEvent("Treffen", "2026-10-02"))
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))

        val weeks = calendar().state.value.weeks

        assertEquals(LocalDate.parse("2026-09-28"), weeks.first().first().date)
        assertEquals(LocalDate.parse("2026-11-01"), weeks.last().last().date)
        assertEquals(DayOfWeek.MONDAY, weeks[1].first().date.dayOfWeek)
        val cells = weeks.flatten().associateBy { it.date }
        assertEquals(listOf(CalendarKind.EVENT), cells.getValue(LocalDate.parse("2026-10-02")).dots.kinds)
        assertEquals(listOf(CalendarKind.INSPECTION), cells.getValue(today).dots.kinds)
        assertEquals(emptyList<CalendarKind>(), cells.getValue(LocalDate.parse("2026-10-03")).dots.kinds)
    }

    @Test
    fun `CA-08 the month changes without limit in both directions, a month other than this one selects its first day`() {
        val calendar = calendar()

        repeat(40) { calendar.nextMonth() }
        assertEquals(YearMonth.of(2030, 2), calendar.state.value.month)
        assertEquals(LocalDate.parse("2030-02-01"), calendar.state.value.selectedDay)

        repeat(40) { calendar.previousMonth() }
        assertEquals(YearMonth.of(2026, 10), calendar.state.value.month)
        assertEquals(today, calendar.state.value.selectedDay)
    }

    @Test
    fun `CA-08 tapping a day selects it and lists its entries, a day of a neighbouring month shows that month`() {
        events.events.value = listOf(calendarEvent("Treffen", "2026-11-01"))
        val calendar = calendar()

        calendar.selectDay(LocalDate.parse("2026-11-01"))

        assertEquals(YearMonth.of(2026, 11), calendar.state.value.month)
        assertEquals(listOf("Treffen"), calendar.state.value.dayRows.map { it.title })
    }

    @Test
    fun `CA-07 the Today action goes to the month of today and selects today`() {
        val calendar = calendar()
        calendar.nextMonth()
        calendar.nextMonth()

        calendar.goToToday()

        assertEquals(YearMonth.of(2026, 10), calendar.state.value.month)
        assertEquals(today, calendar.state.value.selectedDay)
    }

    @Test
    fun `CA-05 a request from the notification shows the month of today with today selected`() {
        val calendar = calendar()
        calendar.nextMonth()
        calendar.selectDay(LocalDate.parse("2026-11-12"))

        focus.showToday()

        assertEquals(YearMonth.of(2026, 10), calendar.state.value.month)
        assertEquals(today, calendar.state.value.selectedDay)
    }

    @Test
    fun `CA-05 the request does not change the view and shows today again on each request`() = runTest {
        settings.calendarView.value = CalendarView.AGENDA
        val calendar = calendar()
        calendar.selectDay(LocalDate.parse("2026-12-03"))
        focus.showToday()
        calendar.selectDay(LocalDate.parse("2026-12-03"))

        focus.showToday()

        assertEquals(CalendarView.AGENDA, calendar.state.value.view)
        assertEquals(today, calendar.state.value.selectedDay)
    }

    @Test
    fun `CA-07 the view is the month the first time, and the view used last is kept on the device`() = runTest {
        val first = calendar()
        assertEquals(CalendarView.MONTH, first.state.value.view)

        first.showView(CalendarView.AGENDA)

        assertEquals(CalendarView.AGENDA, settings.calendarView.value)
        assertEquals(CalendarView.AGENDA, first.state.value.view)
        assertEquals(CalendarView.AGENDA, calendar().state.value.view)
    }

    @Test
    fun `CA-02 the plus starts a new event on the selected day in the month and on today in the agenda`() {
        val calendar = calendar()
        calendar.selectDay(LocalDate.parse("2026-10-12"))
        assertEquals(LocalDate.parse("2026-10-12"), calendar.state.value.newEventDay)

        settings.calendarView.value = CalendarView.AGENDA
        assertEquals(today, calendar.state.value.newEventDay)
    }

    @Test
    fun `CA-10 CA-12 the selected day lists events by time, then by title, then the due items`() {
        events.events.value = listOf(
            calendarEvent("Zeta", "2026-10-31"),
            calendarEvent("Abend", "2026-10-31", time = "20:00"),
            calendarEvent("Wanderung", "2026-10-25", end = "2026-11-05"),
        )
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))
        tasks.tasks.value = listOf(task("Gläser", "2026-10-31"))

        val rows = calendar().state.value.dayRows

        assertEquals(listOf("Abend", "Wanderung", "Zeta", "Linde", "Gläser"), rows.map { it.title })
        assertEquals(
            listOf(CalendarKind.EVENT, CalendarKind.EVENT, CalendarKind.EVENT, CalendarKind.INSPECTION, CalendarKind.TASK),
            rows.map { it.kind },
        )
        assertEquals(java.time.LocalTime.of(20, 0), rows.first().time)
    }

    @Test
    fun `CA-10 an event names its apiary or its colony, and nothing for a deleted apiary`() {
        val hang = apiary("Hang")
        apiaries.apiaries.value = listOf(hang)
        events.events.value = listOf(
            calendarEvent("Am Stand", "2026-10-31", apiaryId = hang.meta.id),
            calendarEvent("Beim Volk", "2026-10-31", colonyId = linde.meta.id),
            calendarEvent("Weg", "2026-10-31", apiaryId = java.util.UUID(9, 9)),
        )

        val rows = calendar().state.value.dayRows

        assertEquals(listOf("Hang", "Linde", null), rows.map { it.subject })
        assertEquals(listOf(true, true, true), rows.map { it.eventId != null })
    }

    @Test
    fun `CA-10 the withdrawal ends, the open out-wintering and the tasks stand on their days`() {
        treatments.treatments.value = listOf(treatment(linde, "2026-10-21", withdrawalDays = 10, product = "Oxalsäure"))
        assessments.assessments.value = listOf(assessment(akazie, 2025, winteringIn = 6))
        tasks.tasks.value = listOf(task("Gläser", "2026-10-31", akazie))
        val calendar = calendar()

        val rows = calendar.state.value.dayRows

        assertEquals(listOf(CalendarKind.OUT_WINTERING, CalendarKind.WITHDRAWAL, CalendarKind.TASK), rows.map { it.kind })
        assertEquals(listOf("Akazie", "Oxalsäure", "Gläser"), rows.map { it.title })
        assertEquals(2025, rows.first().year)
    }

    @Test
    fun `CA-11 an overdue inspection is shown on today with its date, not on its past day`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        val calendar = calendar()

        val shown = calendar.state.value.dayRows.single()
        calendar.selectDay(LocalDate.parse("2026-10-27"))

        assertEquals(LocalDate.parse("2026-10-27"), shown.overdueSince)
        assertEquals(emptyList<CalendarRow>(), calendar.state.value.dayRows)
    }

    @Test
    fun `CA-12 the inspections of one apiary on one day are one row with its colonies, and tasks are grouped by WA-17`() {
        val hang = apiary("Hang")
        val v1 = hive("V-1", apiaryId = hang.meta.id)
        val v2 = hive("V-2", apiaryId = hang.meta.id)
        apiaries.apiaries.value = listOf(hang)
        hives.hives.value = listOf(v1, v2)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"), inspection(akazie, "2026-10-24"))
        tasks.tasks.value = listOf(task("Füttern", "2026-10-31", linde), task("Füttern", "2026-10-31", akazie))

        val rows = calendar().state.value.dayRows

        assertEquals(listOf("Hang", "Füttern"), rows.map { it.title })
        assertEquals(listOf(2, 2), rows.map { it.members.size })
        assertEquals(setOf(linde.meta.id, akazie.meta.id), rows.first().members.mapNotNull { it.colonyId }.toSet())
        assertEquals(setOf("Linde", "Akazie"), rows.first().members.map { it.title }.toSet())
    }

    @Test
    fun `CA-13 an entry carries what a tap opens, the colony, the treatment, the assessment, the task or the event`() {
        val oxal = treatment(linde, "2026-10-21", withdrawalDays = 10)
        val open = assessment(akazie, 2025, winteringIn = 6)
        val honey = task("Gläser", "2026-10-31")
        val meeting = calendarEvent("Treffen", "2026-10-31")
        treatments.treatments.value = listOf(oxal)
        assessments.assessments.value = listOf(open)
        tasks.tasks.value = listOf(honey)
        events.events.value = listOf(meeting)
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))

        val rows = calendar().state.value.dayRows.associateBy { it.kind }

        assertEquals(meeting.meta.id, rows.getValue(CalendarKind.EVENT).eventId)
        assertEquals(linde.meta.id, rows.getValue(CalendarKind.INSPECTION).colonyId)
        assertEquals(oxal.meta.id, rows.getValue(CalendarKind.WITHDRAWAL).treatmentId)
        assertEquals(linde.meta.id, rows.getValue(CalendarKind.WITHDRAWAL).colonyId)
        assertEquals(open.meta.id, rows.getValue(CalendarKind.OUT_WINTERING).assessmentId)
        assertEquals(honey.meta.id, rows.getValue(CalendarKind.TASK).taskId)
    }

    @Test
    fun `CA-14 the filter by apiary of the due overview applies, events without apiary and colony stay`() {
        val hang = apiary("Hang")
        val wald = apiary("Wald")
        val v1 = hive("V-1", apiaryId = hang.meta.id)
        val v2 = hive("V-2", apiaryId = wald.meta.id)
        apiaries.apiaries.value = listOf(hang, wald)
        hives.hives.value = listOf(v1, v2)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"), inspection(akazie, "2026-10-24"))
        events.events.value = listOf(
            calendarEvent("Frei", "2026-10-31"),
            calendarEvent("Bei Hang", "2026-10-31", apiaryId = hang.meta.id),
            calendarEvent("Bei Wald", "2026-10-31", apiaryId = wald.meta.id),
            calendarEvent("Volk Wald", "2026-10-31", colonyId = akazie.meta.id),
        )
        val calendar = calendar()

        filter.setApiary(hang.meta.id)

        assertEquals(hang.meta.id, calendar.state.value.apiaryId)
        assertEquals(listOf("Bei Hang", "Frei", "Linde"), calendar.state.value.dayRows.map { it.title })
        assertEquals(listOf("Hang", "Wald"), calendar.state.value.apiaries.map { it.second })

        calendar.setApiary(null)
        assertNull(filter.apiaryId.value)
        assertEquals(6, calendar.state.value.dayRows.size)
    }

    @Test
    fun `CA-14 only mine leaves out the tasks of others, events always stay`() {
        val me = person("Anna")
        val other = person("Ben")
        persons.persons.value = listOf(me, other)
        settings.myPerson.value = me.meta.id
        tasks.tasks.value = listOf(
            task("Meine", "2026-10-31").copy(personId = me.meta.id),
            task("Seine", "2026-10-31").copy(personId = other.meta.id),
            task("Jeder", "2026-10-31"),
        )
        events.events.value = listOf(calendarEvent("Treffen", "2026-10-31"))
        val calendar = calendar()

        calendar.setOnlyMine(true)

        assertTrue(calendar.state.value.canLimitToMine)
        assertTrue(calendar.state.value.onlyMine)
        assertEquals(listOf("Treffen", "Jeder", "Meine"), calendar.state.value.dayRows.map { it.title })
    }

    @Test
    fun `CA-14 with the inspection reminders off no inspections are shown`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))
        settings.inspectionReminders.value = false

        val state = calendar().state.value

        assertFalse(state.inspectionReminders)
        assertEquals(emptyList<CalendarRow>(), state.dayRows)
    }

    @Test
    fun `CA-09 the agenda lists the days from today on that have entries, overdue items under today, nothing before today`() {
        settings.calendarView.value = CalendarView.AGENDA
        events.events.value = listOf(
            calendarEvent("Gestern", "2026-10-30"),
            calendarEvent("Morgen", "2026-11-01"),
            calendarEvent("Zu weit", "2027-11-02"),
            calendarEvent("Noch drin", "2027-10-31"),
        )
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))

        val agenda = calendar().state.value.agenda

        assertEquals(listOf("2026-10-31", "2026-11-01", "2027-10-31"), agenda.map { it.date.toString() })
        assertEquals(listOf("Linde"), agenda.first().rows.map { it.title })
        assertEquals(listOf("Noch drin"), agenda.last().rows.map { it.title })
    }

    @Test
    fun `CA-09 an event over several days is listed on each of them`() {
        settings.calendarView.value = CalendarView.AGENDA
        events.events.value = listOf(calendarEvent("Wanderung", "2026-11-02", end = "2026-11-04"))

        assertEquals(listOf("2026-11-02", "2026-11-03", "2026-11-04"), calendar().state.value.agenda.map { it.date.toString() })
    }

    @Test
    fun `CA-12 a grouped row shows its members only when it was opened`() {
        val hang = apiary("Hang")
        val v1 = hive("V-1", apiaryId = hang.meta.id)
        val v2 = hive("V-2", apiaryId = hang.meta.id)
        apiaries.apiaries.value = listOf(hang)
        hives.hives.value = listOf(v1, v2)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"), inspection(akazie, "2026-10-24"))
        val calendar = calendar()
        val key = calendar.state.value.dayRows.single().key

        assertFalse(key in calendar.state.value.expanded)
        calendar.toggle(key)
        assertTrue(key in calendar.state.value.expanded)
        calendar.toggle(key)
        assertFalse(key in calendar.state.value.expanded)
    }

    @Test
    fun `CA-15 LO-01 the calendar is calculated on the dispatcher for computations, not on the main thread`() {
        calendar()

        assertTrue(computation.dispatched > 0)
    }
}
