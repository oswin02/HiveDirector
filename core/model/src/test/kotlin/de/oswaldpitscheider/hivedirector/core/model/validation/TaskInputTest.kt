package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TITLE_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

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
}
