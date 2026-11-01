package de.oswaldpitscheider.hivedirector.feature.reminders.reminder

import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeReminderRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.reminder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ReminderEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val reminders = FakeReminderRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")

    init {
        colonies.colonies.value = listOf(linde, akazie)
    }

    private fun editOf(id: UUID? = null, colonyId: UUID? = null) =
        ReminderEditViewModel(id, colonyId, reminders, colonies, TEST_CLOCK, TEST_ZONE)

    private fun ReminderEditViewModel.change(block: ReminderForm.() -> ReminderForm) = update(state.value.form.block())

    private val saved: Reminder get() = reminders.reminders.value.single()

    @Test
    fun `RM-20 a reminder is saved with a title and a future due date, without a colony`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.dueDate)
        edit.change { copy(title = "Gläser bestellen", dueDate = TODAY.plusDays(30)) }

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals("Gläser bestellen", saved.title)
        assertEquals(TODAY.plusDays(30), saved.dueDate)
        assertNull(saved.colonyId)
        assertNull(saved.notes)
    }

    @Test
    fun `RM-20 a reminder added on the colony belongs to it, and the colony can be picked`() {
        val edit = editOf(colonyId = linde.meta.id)
        assertEquals(listOf(null, akazie.meta.id, linde.meta.id), edit.state.value.colonies.map { it.first })
        edit.change { copy(title = "Honigraum aufsetzen", notes = "zweiter") }

        edit.save()

        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals("zweiter", saved.notes)
    }

    @Test
    fun `RM-20 a missing title is shown at the field`() {
        val edit = editOf()

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.TITLE_MISSING, edit.state.value.errors[ReminderField.TITLE])
    }

    @Test
    fun `RM-21 editing a done reminder keeps it done`() {
        val existing = reminder("Füttern", "2026-10-20", linde, doneAt = CHANGED_AT)
        reminders.reminders.value = listOf(existing)
        val edit = editOf(existing.meta.id)
        assertEquals("Füttern", edit.state.value.form.title)
        assertEquals(linde.meta.id, edit.state.value.form.colonyId)

        edit.change { copy(title = "Füttern!") }
        edit.save()

        assertEquals("Füttern!", saved.title)
        assertEquals(CHANGED_AT, saved.doneAt)
    }

    @Test
    fun `deleting asks first and then removes the reminder`() {
        val existing = reminder("Füttern", "2026-10-20")
        reminders.reminders.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(reminders.reminders.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `a reminder that no longer exists closes the screen`() {
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }
}
