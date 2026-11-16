package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// ST-03: pieces are whole numbers, kg and litre have up to three decimals; entered as text, stored in thousandths.
class StockQuantityTest {

    private fun parse(text: String, unit: StockUnit) = parseStockQuantity(text, unit)

    @Test
    fun `ST-03 pieces are whole numbers`() {
        assertEquals(Validated.Valid(240_000), parse("240", StockUnit.PIECE))
        assertEquals(Validated.Invalid(setOf(ValidationError.QUANTITY_NOT_WHOLE)), parse("2,5", StockUnit.PIECE))
        assertEquals(Validated.Valid(5_000), parse("5,0", StockUnit.PIECE))
    }

    @Test
    fun `ST-03 kilograms and litres take up to three decimals with comma or point`() {
        assertEquals(Validated.Valid(2_500), parse("2,5", StockUnit.KG))
        assertEquals(Validated.Valid(12_345), parse("12.345", StockUnit.LITRE))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS)), parse("1,2345", StockUnit.KG))
    }

    @Test
    fun `ST-03 text that is no number, an empty field and zero are refused`() {
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parse("viel", StockUnit.KG))
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING)), parse("  ", StockUnit.PIECE))
        assertEquals(Validated.Invalid(setOf(ValidationError.QUANTITY_ZERO)), parse("0", StockUnit.PIECE))
        assertEquals(Validated.Invalid(setOf(ValidationError.QUANTITY_ZERO)), parse("0,000", StockUnit.KG))
    }

    @Test
    fun `ST-05 a counted stock may be zero`() {
        assertEquals(Validated.Valid(0), parseStockQuantity("0", StockUnit.PIECE, allowZero = true))
        assertEquals(Validated.Valid(12_000), parseStockQuantity("12", StockUnit.PIECE, allowZero = true))
        assertEquals(Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING)), parseStockQuantity("", StockUnit.PIECE, allowZero = true))
    }

    @Test
    fun `ST-03 a minimum may be empty or zero, and in pieces it is whole`() {
        assertEquals(Validated.Valid(null), parseStockMinimum("  ", StockUnit.PIECE))
        assertEquals(Validated.Valid(0), parseStockMinimum("0", StockUnit.KG))
        assertEquals(Validated.Valid(50_000), parseStockMinimum("50", StockUnit.PIECE))
        assertEquals(Validated.Valid(2_500), parseStockMinimum("2,5", StockUnit.KG))
        assertEquals(Validated.Invalid(setOf(ValidationError.QUANTITY_NOT_WHOLE)), parseStockMinimum("2,5", StockUnit.PIECE))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), parseStockMinimum("viel", StockUnit.KG))
        // Without a unit chosen yet the unit error speaks; the number is read as a plain amount.
        assertEquals(Validated.Valid(2_500), parseStockMinimum("2,5", null))
    }
}
