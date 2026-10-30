package de.oswaldpitscheider.hivedirector.core.model.validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TextTest {

    @Test
    fun `IN-07 text is trimmed`() {
        assertEquals("calm colony", normalizeText("  calm colony \n"))
    }

    @Test
    fun `IN-07 empty or blank text becomes null`() {
        assertNull(normalizeText(""))
        assertNull(normalizeText("   \t"))
        assertNull(normalizeText(null))
    }
}
