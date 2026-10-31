package de.oswaldpitscheider.hivedirector.core.model.validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

// Screens and navigation, principles: decimal fields accept comma and point; other text is rejected.
class DecimalTest {

    @Test
    fun `an empty field is no value`() {
        assertEquals(Validated.Valid(null), parseDecimal("  "))
    }

    @Test
    fun `a point is the decimal separator`() {
        assertEquals(Validated.Valid(46.4983), parseDecimal("46.4983"))
    }

    @Test
    fun `a comma is the decimal separator`() {
        assertEquals(Validated.Valid(11.3548), parseDecimal(" 11,3548 "))
    }

    @Test
    fun `negative and whole numbers are accepted`() {
        assertEquals(Validated.Valid(-33.0), parseDecimal("-33"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["abc", "1,2,3", "1.", ",5", "1e5", "NaN", "Infinity", "--1", "1 000"])
    fun `text that is not a number is rejected`(text: String) {
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseDecimal(text))
    }
}
