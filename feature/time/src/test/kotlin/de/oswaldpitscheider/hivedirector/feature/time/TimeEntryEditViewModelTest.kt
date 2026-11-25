package de.oswaldpitscheider.hivedirector.feature.time

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// TT-01, TT-02, TT-03, TT-06: the form of a time entry.
class TimeEntryEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val entries = FakeTimeEntryRepository()
    private val apiaries = FakeApiaryRepository()
    private val colonies = FakeColonyRepository()
    private val settings = FakeSettingsRepository()
    private val persons = FakePersonRepository()
    private val hans = person("Hans")
    private val anna = person("Anna")
    private val linde = apiary("Linde")
    private val akazie = colony("Akazie")

    init {
        apiaries.apiaries.value = listOf(linde)
        colonies.colonies.value = listOf(akazie)
        persons.persons.value = listOf(anna, hans)
        settings.myPerson.value = hans.meta.id
    }

    private fun new(prefill: TimerPrefill? = null) = TimeEntryEditViewModel(null, prefill, entries, apiaries, colonies, persons, settings, { TEST_DEVICE }, TEST_CLOCK, TEST_ZONE)

    private fun existing(entry: TimeEntry) = TimeEntryEditViewModel(entry.meta.id, null, entries, apiaries, colonies, persons, settings, { TEST_DEVICE }, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `TT-01 a new entry starts today, with no duration and no activity`() {
        val state = new().state.value

        assertTrue(state.isNew)
        assertEquals(TODAY, state.form.date)
        assertEquals("", state.form.hours)
        assertEquals("", state.form.minutes)
        assertNull(state.form.activity)
    }

    @Test
    fun `TT-01 TT-02 hours and minutes are saved as the duration of the person of the device`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(hours = "1", minutes = "30", activity = ActivityType.HARVEST, notes = " Honigraum "))

        viewModel.save()

        val saved = entries.entries.value.single()
        assertEquals(90, saved.durationMinutes)
        assertEquals(hans.meta.id, saved.personId)
        assertEquals(ActivityType.HARVEST, saved.activity)
        assertEquals("Honigraum", saved.notes)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `TT-01 only minutes or only hours are enough`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(minutes = "45", activity = ActivityType.OTHER))
        viewModel.save()
        val second = new()
        second.update(second.state.value.form.copy(hours = "2", activity = ActivityType.OTHER))
        second.save()

        assertEquals(listOf(45, 120), entries.entries.value.map { it.durationMinutes })
    }

    @Test
    fun `TT-01 TT-02 a missing duration or activity is shown at its field, and nothing is saved`() {
        val viewModel = new()

        viewModel.save()

        assertEquals(ValidationError.DURATION_OUT_OF_RANGE, viewModel.state.value.errors[TimeField.DURATION])
        assertEquals(ValidationError.ACTIVITY_MISSING, viewModel.state.value.errors[TimeField.ACTIVITY])
        assertTrue(entries.entries.value.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `TT-01 a duration over 24 hours is rejected`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(hours = "25", activity = ActivityType.OTHER))

        viewModel.save()

        assertEquals(ValidationError.DURATION_OUT_OF_RANGE, viewModel.state.value.errors[TimeField.DURATION])
    }

    @Test
    fun `TT-01 an entry names an apiary or a colony`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(minutes = "10", activity = ActivityType.OTHER, subject = TimeSubject.Colony(akazie.meta.id)))
        viewModel.save()
        val second = new()
        second.update(second.state.value.form.copy(minutes = "10", activity = ActivityType.OTHER, subject = TimeSubject.Apiary(linde.meta.id)))
        second.save()

        assertEquals(listOf(akazie.meta.id to null, null to linde.meta.id), entries.entries.value.map { it.colonyId to it.apiaryId })
    }

    @Test
    fun `TT-01 a new entry has the person of the device preselected, among the active persons`() {
        val inactive = person("Karl", active = false)
        persons.persons.value = listOf(anna, hans, inactive)

        val state = new().state.value

        assertEquals(hans.meta.id, state.form.personId)
        assertEquals(listOf(anna.meta.id to "Anna", hans.meta.id to "Hans"), state.personOptions)
    }

    @Test
    fun `TT-01 another person can be chosen, and the entry is saved for them`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(personId = anna.meta.id, minutes = "20", activity = ActivityType.OTHER))

        viewModel.save()

        assertEquals(anna.meta.id, entries.entries.value.single().personId)
    }

    @Test
    fun `TT-01 without This is me a person is chosen, and without one nothing is saved`() {
        settings.myPerson.value = null
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(minutes = "10", activity = ActivityType.OTHER))
        assertNull(viewModel.state.value.form.personId)

        viewModel.save()

        assertTrue(viewModel.state.value.personMissing)
        assertTrue(entries.entries.value.isEmpty())

        viewModel.update(viewModel.state.value.form.copy(personId = anna.meta.id))
        assertFalse(viewModel.state.value.personMissing)
        viewModel.save()

        assertEquals(anna.meta.id, entries.entries.value.single().personId)
    }

    @Test
    fun `TT-03 an entry from the timer starts with its minutes, activity and apiary`() {
        val state = new(TimerPrefill(95, ActivityType.FEEDING, linde.meta.id)).state.value

        assertEquals("1", state.form.hours)
        assertEquals("35", state.form.minutes)
        assertEquals(ActivityType.FEEDING, state.form.activity)
        assertEquals(TimeSubject.Apiary(linde.meta.id), state.form.subject)
    }

    @Test
    fun `TT-03 a timer that ran too long leaves the duration empty`() {
        val state = new(TimerPrefill(null, ActivityType.OTHER, null)).state.value

        assertEquals("", state.form.hours)
        assertEquals("", state.form.minutes)
    }

    @Test
    fun `TT-06 an entry is opened with its values and saved again`() {
        val entry = TimeEntry(testMeta(), hans.meta.id, TODAY.minusDays(2), 135, ActivityType.WORKSHOP, linde.meta.id, null, "Zargen")
        entries.entries.value = listOf(entry)
        val viewModel = existing(entry)

        val form = viewModel.state.value.form
        assertEquals(TODAY.minusDays(2), form.date)
        assertEquals("2", form.hours)
        assertEquals("15", form.minutes)
        assertEquals(ActivityType.WORKSHOP, form.activity)
        assertEquals(TimeSubject.Apiary(linde.meta.id), form.subject)

        viewModel.update(form.copy(minutes = "20"))
        viewModel.save()

        assertEquals(140, entries.entries.value.single().durationMinutes)
        assertEquals(hans.meta.id, entries.entries.value.single().personId)
    }

    @Test
    fun `TT-06 an entry is deleted after a confirmation`() {
        val entry = TimeEntry(testMeta(), hans.meta.id, TODAY, 30, ActivityType.OTHER)
        entries.entries.value = listOf(entry)
        val viewModel = existing(entry)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertTrue(entries.entries.value.isEmpty())
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `TT-06 an entry that is gone closes the form`() {
        val viewModel = TimeEntryEditViewModel(UUID.randomUUID(), null, entries, apiaries, colonies, persons, settings, { TEST_DEVICE }, TEST_CLOCK, TEST_ZONE)

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `TT-06 an entry of another person opens read-only and can be neither saved nor deleted`() {
        val foreign = TimeEntry(testMeta(), UUID.randomUUID(), TODAY, 60, ActivityType.INSPECTION)
        entries.entries.value = listOf(foreign)
        val viewModel = existing(foreign)

        assertTrue(viewModel.state.value.readOnly)
        viewModel.update(viewModel.state.value.form.copy(hours = "5"))
        viewModel.save()
        viewModel.confirmDelete()

        assertEquals(60, entries.entries.value.single().durationMinutes)
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `TT-06 without a person on the device every existing entry is read-only, an own one is not`() {
        val own = TimeEntry(testMeta(), hans.meta.id, TODAY, 60, ActivityType.INSPECTION)
        entries.entries.value = listOf(own)
        assertFalse(existing(own).state.value.readOnly)

        settings.myPerson.value = null

        assertTrue(existing(own).state.value.readOnly)
    }

    @Test
    fun `TT-06 an entry for another person opens editable on the device that made it, and read-only on any other`() {
        val made = TimeEntry(testMeta(), UUID.randomUUID(), TODAY, 60, ActivityType.INSPECTION, createdBy = TEST_DEVICE)
        val other = TimeEntry(testMeta(), UUID.randomUUID(), TODAY, 60, ActivityType.INSPECTION, createdBy = UUID.randomUUID())
        entries.entries.value = listOf(made, other)

        val viewModel = existing(made)
        assertFalse(viewModel.state.value.readOnly)
        viewModel.update(viewModel.state.value.form.copy(hours = "5"))
        viewModel.save()

        assertEquals(300, entries.entries.value.first { it.meta.id == made.meta.id }.durationMinutes)
        assertTrue(existing(other).state.value.readOnly)
    }

    @Test
    fun `TT-06 the device that made an entry may delete it also without a person on the device`() {
        val made = TimeEntry(testMeta(), UUID.randomUUID(), TODAY, 60, ActivityType.INSPECTION, createdBy = TEST_DEVICE)
        entries.entries.value = listOf(made)
        settings.myPerson.value = null
        val viewModel = existing(made)

        assertFalse(viewModel.state.value.readOnly)
        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertTrue(entries.entries.value.isEmpty())
    }
}
