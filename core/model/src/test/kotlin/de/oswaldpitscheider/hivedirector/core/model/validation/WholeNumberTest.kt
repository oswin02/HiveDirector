package de.oswaldpitscheider.hivedirector.core.model.validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

// Whole-number form fields such as the queen year (HM-26) or the inspection interval (HM-22).
class WholeNumberTest {

    @Test
    fun `an empty field is no value`() {
        assertEquals(Validated.Valid(null), parseWholeNumber(" "))
    }

    @Test
    fun `digits are a number`() {
        assertEquals(Validated.Valid(2025), parseWholeNumber(" 2025 "))
    }

    @ParameterizedTest
    @ValueSource(strings = ["2O25", "7,5", "7.5", "-3", "+3", "1 000", "99999999999"])
    fun `text that is not a whole number is rejected`(text: String) {
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseWholeNumber(text))
    }
}
