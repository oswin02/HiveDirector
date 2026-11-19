package de.oswaldpitscheider.hivedirector.feature.about

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// UM-01: the manual in the language of the app, else in English.
class ManualLanguagesTest {

    @Test
    fun `UM-01 the language of the app is taken when the manual has it`() {
        assertEquals("de", ManualLanguages.choose("de", listOf("de", "en")))
    }

    @Test
    fun `UM-01 a language without a manual gets the English one`() {
        assertEquals("en", ManualLanguages.choose("fr", listOf("de", "en")))
        assertEquals("en", ManualLanguages.choose("de", listOf("en")))
    }

    @Test
    fun `UM-01 without an English manual and without the language there is none`() {
        assertNull(ManualLanguages.choose("fr", listOf("de")))
        assertNull(ManualLanguages.choose("en", emptyList()))
    }
}
