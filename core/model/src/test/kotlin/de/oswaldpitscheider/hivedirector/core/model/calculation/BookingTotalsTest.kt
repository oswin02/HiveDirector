package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

// MO-06: the sums of the bookings of a month and the filters of the list.
class BookingTotalsTest {

    private fun booking(type: BookingType, category: BookingCategory, cents: Int, date: String = "2026-10-15") =
        Booking(testMeta(), type, LocalDate.parse(date), category, amountCents = cents)

    private val sale = booking(BookingType.INCOME, BookingCategory.HONEY_SALES, 50_000)
    private val grant = booking(BookingType.INCOME, BookingCategory.SUBSIDIES, 20_000, "2026-10-10")
    private val jars = booking(BookingType.EXPENSE, BookingCategory.MATERIAL, 12_000, "2026-10-12")
    private val feed = booking(BookingType.EXPENSE, BookingCategory.FEED, 8_000, "2026-10-02")

    @Test
    fun `MO-06 the sums are the income, the expenses and the result`() {
        val sums = BookingTotals.of(listOf(sale, grant, jars, feed))

        assertEquals(BookingSums(incomeCents = 70_000, expenseCents = 20_000), sums)
        assertEquals(50_000, sums.resultCents)
    }

    @Test
    fun `MO-06 the result is negative when the expenses are higher`() {
        assertEquals(-8_000, BookingTotals.of(listOf(feed)).resultCents)
    }

    @Test
    fun `MO-06 without bookings the sums are zero`() {
        assertEquals(BookingSums(0, 0), BookingTotals.of(emptyList()))
        assertEquals(0, BookingTotals.of(emptyList()).resultCents)
    }

    @Test
    fun `MO-06 the list is sorted by date, the newest first`() {
        assertEquals(listOf(sale, jars, grant, feed), BookingTotals.list(listOf(feed, grant, sale, jars), type = null, category = null))
    }

    @Test
    fun `MO-06 a filter chooses income, expenses or both`() {
        val all = listOf(feed, sale, jars, grant)

        assertEquals(listOf(sale, grant), BookingTotals.list(all, BookingType.INCOME, null))
        assertEquals(listOf(jars, feed), BookingTotals.list(all, BookingType.EXPENSE, null))
    }

    @Test
    fun `MO-06 a filter chooses one category`() {
        val all = listOf(feed, sale, jars, grant)

        assertEquals(listOf(jars), BookingTotals.list(all, null, BookingCategory.MATERIAL))
        assertEquals(emptyList<Booking>(), BookingTotals.list(all, BookingType.INCOME, BookingCategory.MATERIAL))
    }
}
