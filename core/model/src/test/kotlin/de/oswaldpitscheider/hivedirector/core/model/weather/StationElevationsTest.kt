package de.oswaldpitscheider.hivedirector.core.model.weather

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// Rules from docs/02-features/growing-degree-sum.md, GD-30.
class StationElevationsTest {

    @Test
    fun `GD-30 the elevation of a station is known by its code`() {
        assertEquals(245, StationElevations.of("83200MS")) // Bozen
        assertEquals(1499, StationElevations.of("02200MS")) // St. Valentin a.d. Haide
        assertEquals(2040, StationElevations.of("00390SF")) // Graun Schöneben
    }

    @Test
    fun `GD-30 a station that is not in the list has no elevation`() {
        assertNull(StationElevations.of("99999XX"))
    }
}
