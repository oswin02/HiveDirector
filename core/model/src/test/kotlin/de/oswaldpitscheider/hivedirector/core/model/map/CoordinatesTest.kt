package de.oswaldpitscheider.hivedirector.core.model.map

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CoordinatesTest {
    @Test
    fun `AM-02 coordinates have at most 6 decimal places without trailing zeros`() {
        assertEquals("46.715201", Coordinates.format(46.7152012345))
        assertEquals("11.6", Coordinates.format(11.6))
        assertEquals("46", Coordinates.format(46.0))
        assertEquals("-0.5", Coordinates.format(-0.5))
    }
}
