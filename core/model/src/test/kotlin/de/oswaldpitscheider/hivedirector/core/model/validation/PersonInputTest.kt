package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PersonInputTest {

    @Test
    fun `WA-01 a person has a trimmed name of 1 to 60 characters`() {
        assertEquals("Hans", PersonInput(name = " Hans ").toEntity(testMeta()).valid().name)
        PersonInput(name = "x".repeat(60)).toEntity(testMeta()).valid()
        PersonInput(name = " ").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING)
        PersonInput(name = "x".repeat(61)).toEntity(testMeta()).assertRejectedWithExactly(NAME_TOO_LONG)
    }

    @Test
    fun `WA-01 a new person is active, and can be marked inactive`() {
        assertTrue(PersonInput(name = "Hans").toEntity(testMeta()).valid().active)
        assertFalse(PersonInput(name = "Hans", active = false).toEntity(testMeta()).valid().active)
    }
}
