package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OwnHiveTypeInputTest {

    @Test
    fun `HT-04 an own type has a trimmed name of 1 to 40 characters`() {
        assertEquals("Warré", OwnHiveTypeInput(" Warré ").toEntity(testMeta()).valid().name)
        OwnHiveTypeInput("x".repeat(40)).toEntity(testMeta()).valid()
        OwnHiveTypeInput(" ").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING)
        OwnHiveTypeInput("x".repeat(41)).toEntity(testMeta()).assertRejectedWithExactly(NAME_TOO_LONG)
    }

    @Test
    fun `HT-10 an own type keeps its colour`() {
        assertEquals(LabelColour.OLIVE, OwnHiveTypeInput("Warré", LabelColour.OLIVE).toEntity(testMeta()).valid().colour)
    }
}
