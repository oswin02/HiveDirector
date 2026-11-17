package de.oswaldpitscheider.hivedirector.core.model.validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// MO-01, MO-04: amounts are typed in euro and stored as whole cents; the VAT rate has one decimal.
class EuroAmountTest {

    @Test
    fun `MO-01 an amount in euro with up to two decimals becomes cents, comma or point`() {
        assertEquals(Validated.Valid(12_000), parseEuroCents("120"))
        assertEquals(Validated.Valid(12_050), parseEuroCents("120,5"))
        assertEquals(Validated.Valid(12_005), parseEuroCents(" 120.05 "))
        assertEquals(Validated.Valid(1), parseEuroCents("0,01"))
        assertEquals(Validated.Valid(99_999_999), parseEuroCents("999999,99"))
    }

    @Test
    fun `MO-01 an empty field, text, zero, more than two decimals and more than 999999,99 are refused`() {
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING)), parseEuroCents("  "))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseEuroCents("viel"))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseEuroCents("-5"))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseEuroCents("1.000,50"))
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_NOT_POSITIVE)), parseEuroCents("0"))
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_NOT_POSITIVE)), parseEuroCents("0,00"))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS)), parseEuroCents("1,234"))
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_TOO_LARGE)), parseEuroCents("1000000"))
    }

    @Test
    fun `MO-04 a VAT rate is optional, from 0 to 100 percent with one decimal, stored in tenths`() {
        assertEquals(Validated.Valid(null), parseVatPermille("  "))
        assertEquals(Validated.Valid(0), parseVatPermille("0"))
        assertEquals(Validated.Valid(100), parseVatPermille("10"))
        assertEquals(Validated.Valid(45), parseVatPermille("4,5"))
        assertEquals(Validated.Valid(1000), parseVatPermille("100"))
    }

    @Test
    fun `MO-04 a rate above 100, with two decimals or no number is refused`() {
        assertEquals(Validated.Invalid(setOf(ValidationError.VAT_OUT_OF_RANGE)), parseVatPermille("100,1"))
        assertEquals(Validated.Invalid(setOf(ValidationError.VAT_OUT_OF_RANGE)), parseVatPermille("101"))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS)), parseVatPermille("4,55"))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseVatPermille("zehn"))
    }

    @Test
    fun `SA-01 a price may be zero, so a gift or a free product can be sold`() {
        assertEquals(Validated.Valid(0), parseEuroCents("0", allowZero = true))
        assertEquals(Validated.Valid(0), parseEuroCents("0,00", allowZero = true))
        assertEquals(Validated.Valid(650), parseEuroCents("6,5", allowZero = true))
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING)), parseEuroCents(" ", allowZero = true))
    }
}

