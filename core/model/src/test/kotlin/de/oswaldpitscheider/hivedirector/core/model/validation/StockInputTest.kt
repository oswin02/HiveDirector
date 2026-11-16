package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// ST-01, ST-02, ST-05: items and bookings of the stock.
class StockInputTest {

    private val today = LocalDate.of(2026, 11, 16)
    private val item = UUID(0, 5)

    @Test
    fun `ST-01 an item has a name, a kind, a unit and optionally a minimum, a place and notes, all trimmed`() {
        val result = StockItemInput(" Glas 500 g ", StockKind.JARS, StockUnit.PIECE, 100_000, " Keller, Regal 2 ", " mit Deckel ")
            .toEntity(testMeta(), active = true) as Validated.Valid

        assertEquals("Glas 500 g", result.value.name)
        assertEquals(100_000, result.value.minimumMilli)
        assertEquals("Keller, Regal 2", result.value.place)
        assertEquals("mit Deckel", result.value.notes)
        assertNull(StockItemInput("Glas", StockKind.JARS, StockUnit.PIECE, place = "  ").toEntity(testMeta(), active = true).let { (it as Validated.Valid).value.place })
    }

    @Test
    fun `ST-01 the name needs 1 to 60 characters, the place at most 60`() {
        fun errors(name: String, place: String? = null) =
            (StockItemInput(name, StockKind.JARS, StockUnit.PIECE, place = place).toEntity(testMeta(), true) as? Validated.Invalid)?.errors

        assertEquals(setOf(ValidationError.NAME_MISSING), errors("  "))
        assertEquals(setOf(ValidationError.NAME_TOO_LONG), errors("a".repeat(61)))
        assertNull(errors("a".repeat(60), "b".repeat(60)))
        assertEquals(setOf(ValidationError.PLACE_TOO_LONG), errors("Glas", "b".repeat(61)))
    }

    @Test
    fun `ST-02 kind and unit are required`() {
        val result = StockItemInput("Glas", null, null).toEntity(testMeta(), true) as Validated.Invalid

        assertEquals(setOf(ValidationError.KIND_MISSING, ValidationError.UNIT_MISSING), result.errors)
    }

    @Test
    fun `ST-03 the minimum of an item in pieces is a whole number and never negative`() {
        fun errors(unit: StockUnit, minimum: Int) =
            (StockItemInput("Glas", StockKind.JARS, unit, minimum).toEntity(testMeta(), true) as? Validated.Invalid)?.errors

        assertEquals(setOf(ValidationError.QUANTITY_NOT_WHOLE), errors(StockUnit.PIECE, 1_500))
        assertNull(errors(StockUnit.KG, 1_500))
        assertEquals(setOf(ValidationError.AMOUNT_NOT_POSITIVE), errors(StockUnit.KG, -1))
        assertNull(errors(StockUnit.KG, 0))
    }

    @Test
    fun `ST-05 a booking has an item, a date that is not in the future, a quantity in or out and a reason`() {
        val booking = StockBookingInput(item, today, -3_000, StockReason.USE, " Hofladen ").toEntity(testMeta(), StockUnit.PIECE, today) as Validated.Valid

        assertEquals(-3_000, booking.value.quantityMilli)
        assertEquals("Hofladen", booking.value.notes)
        assertEquals(
            setOf(ValidationError.DATE_IN_FUTURE),
            (StockBookingInput(item, today.plusDays(1), 1_000, StockReason.PURCHASE).toEntity(testMeta(), StockUnit.PIECE, today) as Validated.Invalid).errors,
        )
    }

    @Test
    fun `ST-05 a booking of nothing is refused, and one in pieces holds whole pieces`() {
        fun errors(milli: Int, unit: StockUnit) =
            (StockBookingInput(item, today, milli, StockReason.CORRECTION).toEntity(testMeta(), unit, today) as? Validated.Invalid)?.errors

        assertEquals(setOf(ValidationError.QUANTITY_ZERO), errors(0, StockUnit.PIECE))
        assertEquals(setOf(ValidationError.QUANTITY_NOT_WHOLE), errors(1_500, StockUnit.PIECE))
        assertNull(errors(1_500, StockUnit.KG))
    }
}
