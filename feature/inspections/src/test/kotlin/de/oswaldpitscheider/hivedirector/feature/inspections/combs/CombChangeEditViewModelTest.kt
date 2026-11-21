package de.oswaldpitscheider.hivedirector.feature.inspections.combs

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCombChangeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.combChange
import de.oswaldpitscheider.hivedirector.core.testing.person
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class CombChangeEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val changes = FakeCombChangeRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()

    private fun editOf(id: UUID? = null) = CombChangeEditViewModel(linde.meta.id, id, changes, colonies, persons, settings, TEST_CLOCK, TEST_ZONE)

    private fun CombChangeEditViewModel.change(block: CombChangeForm.() -> CombChangeForm) = update(state.value.form.block())

    private val saved: CombChange get() = changes.changes.value.single()

    @Test
    fun `CB-02 a new record starts today with every row at 0 and this device's person, and is saved with its values`() {
        val hans = person("Hans").also { persons.persons.value = listOf(it) }
        settings.myPerson.value = hans.meta.id
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)
        assertEquals(CombChanges.NONE, edit.state.value.form.changes)
        assertEquals(hans.meta.id, edit.state.value.form.personId)
        assertEquals("Linde", edit.state.value.colonyName)

        edit.change { copy(changes = CombChanges(foundation = 2, honeySupers = 1), notes = "Raps") }
        edit.save(TASK)

        assertTrue(edit.state.value.closed)
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(CombChanges(foundation = 2, honeySupers = 1), saved.changes)
        assertEquals("Raps", saved.notes)
        assertEquals(hans.meta.id, saved.personId)
    }

    @Test
    fun `CB-02 every row at 0 without drone brood cut is not saved and the form says so`() {
        val edit = editOf()

        edit.save(TASK)

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.COMB_CHANGE_EMPTY, edit.state.value.errors[CombChangeField.CHANGES])
        assertTrue(changes.changes.value.isEmpty())
    }

    @Test
    fun `CB-04 the reminder shows only with drone frames above 0 or drone brood cut, on and in 7 days`() {
        val edit = editOf()
        assertFalse(edit.state.value.offersReminder)

        edit.change { copy(changes = CombChanges(droneFrames = -1)) }
        assertFalse(edit.state.value.offersReminder)
        edit.change { copy(changes = CombChanges(droneFrames = 1)) }
        assertTrue(edit.state.value.offersReminder)
        edit.change { copy(changes = CombChanges.NONE, droneBroodCut = true) }
        assertTrue(edit.state.value.offersReminder)
        assertTrue(edit.state.value.form.remind)
        assertEquals("7", edit.state.value.form.remindDays)
    }

    @Test
    fun `CB-04 saving creates the task to cut drone brood on the date plus the days, none when switched off`() {
        val edit = editOf()
        edit.change { copy(date = TODAY.minusDays(2), droneBroodCut = true, remindDays = "9") }

        edit.save(TASK)

        val task = changes.followUps.single()
        assertEquals(linde.meta.id, task.colonyId)
        assertEquals(TODAY.plusDays(7), task.dueDate)
        assertEquals(TASK, task.title)

        val quiet = editOf()
        quiet.change { copy(changes = CombChanges(droneFrames = 1), remind = false) }
        quiet.save(TASK)
        assertEquals(1, changes.followUps.size)
    }

    @Test
    fun `CB-04 no task without drone frames or drone brood cut, and days outside 1 to 60 are rejected`() {
        val edit = editOf()
        edit.change { copy(changes = CombChanges(honeySupers = 1)) }
        edit.save(TASK)
        assertTrue(changes.followUps.isEmpty())

        listOf("0", "61", "x").forEach { days ->
            val wrong = editOf()
            wrong.change { copy(droneBroodCut = true, remindDays = days) }
            wrong.save(TASK)
            assertEquals(ValidationError.REMINDER_DAYS_OUT_OF_RANGE, wrong.state.value.errors[CombChangeField.REMIND_DAYS])
            assertFalse(wrong.state.value.closed)
        }
        assertEquals(1, changes.changes.value.size)
    }

    @Test
    fun `CB-05 an opened record shows its values, saving increases its version and offers no reminder`() {
        val record = combChange(linde, "2026-10-20", CombChanges(droneFrames = 1), droneBroodCut = true)
        changes.changes.value = listOf(record)
        val edit = editOf(record.meta.id)
        assertEquals(CombChanges(droneFrames = 1), edit.state.value.form.changes)
        assertTrue(edit.state.value.form.droneBroodCut)
        assertFalse(edit.state.value.offersReminder)

        edit.change { copy(changes = CombChanges(droneFrames = 1, honeySupers = 1)) }
        edit.save(TASK)

        assertEquals(2, saved.meta.version)
        assertEquals(1, saved.changes.honeySupers)
        assertTrue(changes.followUps.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `CB-05 delete asks first, then deletes the record and closes`() {
        val record = combChange(linde, "2026-10-20", CombChanges(honeySupers = 1))
        changes.changes.value = listOf(record)
        val edit = editOf(record.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(changes.changes.value.isEmpty())
        assertTrue(edit.state.value.closed)
        assertNull(edit.state.value.errors[CombChangeField.CHANGES])
    }

    private companion object {
        const val TASK = "Drohnenbrut schneiden"
    }
}
