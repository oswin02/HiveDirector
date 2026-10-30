package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class QueenColourTest {

    @ParameterizedTest
    @CsvSource(
        "2021, WHITE", "2026, WHITE",
        "2022, YELLOW", "2027, YELLOW",
        "2023, RED", "2028, RED",
        "2024, GREEN", "2029, GREEN",
        "2025, BLUE", "2030, BLUE",
    )
    fun `HM-23 the marking colour follows the last digit of the queen year`(year: Int, colour: QueenColour) {
        assertEquals(colour, QueenColour.forYear(year))
    }

    @Test
    fun `HM-23 without a queen year there is no colour`() {
        assertNull(QueenColour.forYear(null))
    }
}
