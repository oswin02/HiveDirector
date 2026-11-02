package de.oswaldpitscheider.hivedirector.feature.reminders.task

import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class TaskEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val tasks = FakeTaskRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")

    init {
        colonies.colonies.value = listOf(linde, akazie)
    }

    private fun editOf(id: UUID? = null, colonyId: UUID? = null) =
        TaskEditViewModel(id, colonyId, tasks, colonies, TEST_CLOCK, TEST_ZONE)

    private fun TaskEditViewModel.change(block: TaskForm.() -> TaskForm) = update(state.value.form.block())

    private val saved: Task get() = tasks.tasks.value.single()

    @Test
    fun `RM-20 a task is saved with a title and a future due date, without a colony`() {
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
    fun `RM-20 a task added on the colony belongs to it, and the colony can be picked`() {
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
        assertEquals(ValidationError.TITLE_MISSING, edit.state.value.errors[TaskField.TITLE])
    }

    @Test
    fun `RM-21 editing a done task keeps it done`() {
        val existing = task("Füttern", "2026-10-20", linde, doneAt = CHANGED_AT)
        tasks.tasks.value = listOf(existing)
        val edit = editOf(existing.meta.id)
        assertEquals("Füttern", edit.state.value.form.title)
        assertEquals(linde.meta.id, edit.state.value.form.colonyId)

        edit.change { copy(title = "Füttern!") }
        edit.save()

        assertEquals("Füttern!", saved.title)
        assertEquals(CHANGED_AT, saved.doneAt)
    }

    @Test
    fun `deleting asks first and then removes the task`() {
        val existing = task("Füttern", "2026-10-20")
        tasks.tasks.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(tasks.tasks.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `a task that no longer exists closes the screen`() {
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }
}
