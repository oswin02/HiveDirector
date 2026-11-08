package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TOO_MANY_SUBJECTS
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TITLE_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

class TaskInputTest {

    @Test
    fun `a blank title is rejected`() {
        TaskInput(dueDate = TODAY, title = "").toEntity(testMeta()).assertRejectedWithExactly(TITLE_MISSING)
    }

    @Test
    fun `text fields are trimmed and blank text becomes null`() {
        val task = TaskInput(dueDate = TODAY, title = " Order jars ", notes = " ").toEntity(testMeta()).valid()

        assertEquals("Order jars", task.title)
        assertNull(task.notes)
    }

    @Test
    fun `RM-21 a task from the form is open`() {
        assertNull(TaskInput(dueDate = TODAY, title = "x").toEntity(testMeta()).valid().doneAt)
    }

    @Test
    fun `WA-03 a task names an apiary and a person in charge`() {
        val apiary = UUID.randomUUID()
        val person = UUID.randomUUID()

        val task = TaskInput(dueDate = TODAY, title = "Durchsicht", apiaryId = apiary, personId = person).toEntity(testMeta()).valid()

        assertEquals(apiary, task.apiaryId)
        assertEquals(person, task.personId)
    }

    @Test
    fun `WA-03 a task names a colony or an apiary, not both`() {
        TaskInput(dueDate = TODAY, title = "x", colonyId = UUID.randomUUID(), apiaryId = UUID.randomUUID())
            .toEntity(testMeta()).assertRejectedWithExactly(TOO_MANY_SUBJECTS)
    }

    @Test
    fun `HV-30 a task names a container, but not together with a colony or an apiary`() {
        val container = UUID.randomUUID()

        assertEquals(container, TaskInput(dueDate = TODAY, title = "Rühren", containerId = container).toEntity(testMeta()).valid().containerId)
        TaskInput(dueDate = TODAY, title = "x", colonyId = UUID.randomUUID(), containerId = container)
            .toEntity(testMeta()).assertRejectedWithExactly(TOO_MANY_SUBJECTS)
        TaskInput(dueDate = TODAY, title = "x", apiaryId = UUID.randomUUID(), containerId = container)
            .toEntity(testMeta()).assertRejectedWithExactly(TOO_MANY_SUBJECTS)
    }
}
