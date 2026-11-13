package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

// TT-04, VL-06: whose records a list shows.
class PersonFilterTest {

    private val hans = UUID.randomUUID()
    private val anna = UUID.randomUUID()

    @Test
    fun `TT-04 VL-06 Mine shows the records of the device's person, and everything while the device has none`() {
        assertTrue(PersonFilter.Mine.shows(hans, me = hans))
        assertFalse(PersonFilter.Mine.shows(anna, me = hans))
        assertTrue(PersonFilter.Mine.shows(anna, me = null))
    }

    @Test
    fun `TT-04 VL-06 All shows everyone, One only the chosen person`() {
        assertTrue(PersonFilter.All.shows(anna, me = hans))
        assertTrue(PersonFilter.One(anna).shows(anna, me = hans))
        assertFalse(PersonFilter.One(anna).shows(hans, me = hans))
    }
}
