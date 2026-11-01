package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TITLE_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReminderInputTest {

    @Test
    fun `a blank title is rejected`() {
        ReminderInput(dueDate = TODAY, title = "").toEntity(testMeta()).assertRejectedWithExactly(TITLE_MISSING)
    }

    @Test
    fun `text fields are trimmed and blank text becomes null`() {
        val reminder = ReminderInput(dueDate = TODAY, title = " Order jars ", notes = " ").toEntity(testMeta()).valid()

        assertEquals("Order jars", reminder.title)
        assertNull(reminder.notes)
    }

    @Test
    fun `RM-21 a reminder from the form is open`() {
        assertNull(ReminderInput(dueDate = TODAY, title = "x").toEntity(testMeta()).valid().doneAt)
    }
}
