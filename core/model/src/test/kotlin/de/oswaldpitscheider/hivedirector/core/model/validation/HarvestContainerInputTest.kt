package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HarvestContainerInputTest {

    @Test
    fun `HV-26 a container has a trimmed name of 1 to 20 characters`() {
        assertEquals("Eimer 1", HarvestContainerInput(" Eimer 1 ").toEntity(testMeta()).valid().name)
        HarvestContainerInput("x".repeat(20)).toEntity(testMeta()).valid()
        HarvestContainerInput(" ").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING)
        HarvestContainerInput("x".repeat(21)).toEntity(testMeta()).assertRejectedWithExactly(NAME_TOO_LONG)
    }
}
