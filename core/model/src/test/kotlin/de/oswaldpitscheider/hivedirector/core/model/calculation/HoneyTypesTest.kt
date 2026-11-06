package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HoneyTypesTest {

    @Test
    fun `HV-23 the honey types used before are offered once each, ignoring case, in natural order`() {
        val used = HoneyTypes.used(listOf("Raps", "linden", null, " "), listOf("Linden", "Blüte", null))

        assertEquals(listOf("Blüte", "linden", "Raps"), used)
    }
}
