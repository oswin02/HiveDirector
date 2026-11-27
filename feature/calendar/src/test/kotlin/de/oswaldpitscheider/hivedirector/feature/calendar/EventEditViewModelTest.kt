package de.oswaldpitscheider.hivedirector.feature.calendar

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.calendarEvent
import de.oswaldpitscheider.hivedirector.core.testing.colony
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// CA-01, CA-02: the form of an event.
class EventEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val events = FakeCalendarEventRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val colonies = FakeColonyRepository()
    private val hang = apiary("Hang")
    private val linde = colony("Linde")

    init {
        apiaries.apiaries.value = listOf(hang)
        colonies.colonies.value = listOf(linde)
    }

    private fun form(id: UUID? = null, day: LocalDate? = null) = EventEditViewModel(id, day, events, apiaries, colonies, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `CA-02 a new event starts on the selected day, or else today`() {
        assertEquals(LocalDate.parse("2026-12-05"), form(day = LocalDate.parse("2026-12-05")).state.value.form.startDate)
        assertEquals(LocalDate.parse("2026-10-31"), form().state.value.form.startDate)
        assertTrue(form().state.value.isNew)
    }

    @Test
    fun `CA-01 an event is saved with its values and the form closes`() {
        val form = form(day = LocalDate.parse("2027-03-12"))
        form.update(form.state.value.form.copy(title = "  Versammlung ", startTime = LocalTime.of(20, 0), notes = "Gasthof"))
        form.pickApiary(hang.meta.id)

        form.save()

        val saved = events.events.value.single()
        assertEquals("Versammlung", saved.title)
        assertEquals(LocalDate.parse("2027-03-12"), saved.startDate)
        assertNull(saved.endDate)
        assertEquals(LocalTime.of(20, 0), saved.startTime)
        assertEquals(hang.meta.id, saved.apiaryId)
        assertEquals("Gasthof", saved.notes)
        assertTrue(form.state.value.closed)
    }

    @Test
    fun `CA-01 an event without a title is not saved and the form says so`() {
        val form = form()

        form.save()

        assertEquals(ValidationError.TITLE_MISSING, form.state.value.errors[EventField.TITLE])
        assertFalse(form.state.value.closed)
        assertEquals(emptyList<Any>(), events.events.value)
    }

    @Test
    fun `CA-01 an end date before the start date, or more than 366 days after it, is not saved and the form says so`() {
        val form = form(day = LocalDate.parse("2026-06-10"))
        form.update(form.state.value.form.copy(title = "Wanderung", endDate = LocalDate.parse("2026-06-09")))

        form.save()
        assertEquals(ValidationError.END_BEFORE_START, form.state.value.errors[EventField.END_DATE])

        form.update(form.state.value.form.copy(endDate = LocalDate.parse("2027-06-12")))
        form.save()
        assertEquals(ValidationError.EVENT_TOO_LONG, form.state.value.errors[EventField.END_DATE])
        assertEquals(emptyList<Any>(), events.events.value)
    }

    @Test
    fun `CA-01 a title of more than 60 characters is not saved and the form says so`() {
        val form = form()
        form.update(form.state.value.form.copy(title = "x".repeat(61)))

        form.save()

        assertEquals(ValidationError.EVENT_TITLE_TOO_LONG, form.state.value.errors[EventField.TITLE])
    }

    @Test
    fun `CA-01 an event names at most one of an apiary and a colony, the later choice replaces the earlier`() {
        val form = form()

        form.pickApiary(hang.meta.id)
        form.pickColony(linde.meta.id)

        assertNull(form.state.value.form.apiaryId)
        assertEquals(linde.meta.id, form.state.value.form.colonyId)

        form.pickApiary(hang.meta.id)
        assertNull(form.state.value.form.colonyId)
        assertEquals(hang.meta.id, form.state.value.form.apiaryId)
    }

    @Test
    fun `CA-01 the choices are the apiaries and the colonies by name`() {
        val state = form().state.value

        assertEquals(listOf(hang.meta.id to "Hang"), state.apiaries)
        assertEquals(listOf(linde.meta.id), state.colonies.map { it.first })
    }

    @Test
    fun `CA-02 tapping an event opens the same form with its values, saving increases its version`() {
        val event = calendarEvent("Treffen", "2026-11-05", end = "2026-11-06", time = "19:30", colonyId = linde.meta.id)
        events.events.value = listOf(event)
        val form = form(id = event.meta.id)

        val loaded = form.state.value.form
        assertFalse(form.state.value.isNew)
        assertEquals("Treffen", loaded.title)
        assertEquals(LocalDate.parse("2026-11-06"), loaded.endDate)
        assertEquals(LocalTime.of(19, 30), loaded.startTime)
        assertEquals(linde.meta.id, loaded.colonyId)

        form.update(loaded.copy(title = "Treffen neu"))
        form.save()

        val saved = events.events.value.single()
        assertEquals("Treffen neu", saved.title)
        assertEquals(event.meta.version + 1, saved.meta.version)
        assertTrue(form.state.value.closed)
    }

    @Test
    fun `CA-02 delete asks first, then deletes the event`() {
        val event = calendarEvent("Treffen", "2026-11-05")
        events.events.value = listOf(event)
        val form = form(id = event.meta.id)

        form.requestDelete()
        assertTrue(form.state.value.confirmingDelete)
        form.dismissDelete()
        assertEquals(1, events.events.value.size)

        form.requestDelete()
        form.confirmDelete()

        assertEquals(emptyList<Any>(), events.events.value)
        assertTrue(form.state.value.closed)
    }

    @Test
    fun `CA-02 an event that no longer exists closes the form`() {
        assertTrue(form(id = UUID(7, 7)).state.value.closed)
    }

    @Test
    fun `CA-04 an event has no person and nothing to mark done`() {
        val fields = EventForm::class.java.declaredFields.map { it.name }

        assertTrue(fields.none { it.contains("person", ignoreCase = true) || it.contains("done", ignoreCase = true) })
    }
}
