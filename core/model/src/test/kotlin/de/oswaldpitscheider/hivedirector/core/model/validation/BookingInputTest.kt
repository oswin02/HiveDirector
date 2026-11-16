package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// MO-01 to MO-04: bookings and their subcategories.
class BookingInputTest {

    private val today = LocalDate.of(2026, 11, 16)

    private fun input(
        type: BookingType = BookingType.EXPENSE,
        category: BookingCategory? = BookingCategory.MATERIAL,
        cents: Int = 12_000,
        vat: Int? = null,
        description: String? = null,
        date: LocalDate = today,
    ) = BookingInput(type, date, category, subcategoryId = null, amountCents = cents, vatPermille = vat, description = description, notes = null)

    @Test
    fun `MO-01 a booking has a type, a date, a category, a gross amount, and optionally a rate, a description and notes, all trimmed`() {
        val sub = UUID(0, 9)
        val booking = BookingInput(BookingType.EXPENSE, today, BookingCategory.MATERIAL, sub, 12_000, 220, " Imkereibedarf Huber ", " 240 Gläser ")
            .toEntity(testMeta(), stockBookingId = null, today = today).valid()

        assertEquals(listOf(BookingType.EXPENSE, BookingCategory.MATERIAL, sub, 12_000, 220), listOf(booking.type, booking.category, booking.subcategoryId, booking.amountCents, booking.vatPermille))
        assertEquals("Imkereibedarf Huber", booking.description)
        assertEquals("240 Gläser", booking.notes)
        assertNull(input(description = "  ").toEntity(testMeta(), null, today).valid().description)
    }

    @Test
    fun `MO-01 a date in the future is refused`() {
        input(date = today.plusDays(1)).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
    }

    @Test
    fun `MO-01 the amount is at least one cent and at most 999999,99 euro`() {
        input(cents = 0).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.AMOUNT_NOT_POSITIVE)
        input(cents = 100_000_000).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.AMOUNT_TOO_LARGE)
        input(cents = 1).toEntity(testMeta(), null, today).valid()
        input(cents = 99_999_999).toEntity(testMeta(), null, today).valid()
    }

    @Test
    fun `MO-01 the description has at most 60 characters`() {
        input(description = "a".repeat(61)).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.DESCRIPTION_TOO_LONG)
        input(description = "a".repeat(60)).toEntity(testMeta(), null, today).valid()
    }

    @Test
    fun `MO-02 the category must be chosen and must belong to the type`() {
        input(category = null).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.CATEGORY_MISSING)
        input(type = BookingType.INCOME, category = BookingCategory.MATERIAL).toEntity(testMeta(), null, today)
            .assertRejectedWithExactly(ValidationError.CATEGORY_TYPE_MISMATCH)
        input(type = BookingType.EXPENSE, category = BookingCategory.HONEY_SALES).toEntity(testMeta(), null, today)
            .assertRejectedWithExactly(ValidationError.CATEGORY_TYPE_MISMATCH)
        input(type = BookingType.INCOME, category = BookingCategory.WAX).toEntity(testMeta(), null, today).valid()
    }

    @Test
    fun `MO-04 a rate is from 0 to 100 percent`() {
        input(vat = 1001).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.VAT_OUT_OF_RANGE)
        input(vat = -1).toEntity(testMeta(), null, today).assertRejectedWithExactly(ValidationError.VAT_OUT_OF_RANGE)
        input(vat = 0).toEntity(testMeta(), null, today).valid()
        input(vat = 1000).toEntity(testMeta(), null, today).valid()
    }

    @Test
    fun `MO-03 a subcategory has a name of 1 to 40 characters, trimmed, below a category`() {
        val sub = BookingSubcategoryInput(BookingCategory.MATERIAL, " Gläser ").toEntity(testMeta()).valid()

        assertEquals(listOf(BookingCategory.MATERIAL, "Gläser"), listOf(sub.category, sub.name))
        BookingSubcategoryInput(BookingCategory.MATERIAL, "  ").toEntity(testMeta()).assertRejectedWithExactly(ValidationError.NAME_MISSING)
        BookingSubcategoryInput(BookingCategory.MATERIAL, "a".repeat(41)).toEntity(testMeta()).assertRejectedWithExactly(ValidationError.NAME_TOO_LONG)
        BookingSubcategoryInput(BookingCategory.MATERIAL, "a".repeat(40)).toEntity(testMeta()).valid()
    }
}
