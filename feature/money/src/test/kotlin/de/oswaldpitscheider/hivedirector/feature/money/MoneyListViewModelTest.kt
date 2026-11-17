package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.testing.sale
import de.oswaldpitscheider.hivedirector.core.testing.product
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.booking
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.YearMonth

/** An exporter for tests that do not export. */
private object FakeNoExporter : BookingExporter {
    override suspend fun export(period: de.oswaldpitscheider.hivedirector.core.model.calculation.ExportPeriod): String? = null
}

// MO-06, MO-10, BU-13: the list of a month with its sums.
class MoneyListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val bookings = FakeBookingRepository()
    private val settings = FakeSettingsRepository().apply { businessFolder.value = "content://business" }
    private val products = FakeProductRepository()
    private val sales = FakeSaleRepository(products)
    private val viewModel by lazy { MoneyListViewModel(bookings, sales, settings, TEST_CLOCK, TEST_ZONE, FakeNoExporter) }
    private val state get() = viewModel.state.value

    private val october = YearMonth.of(2026, 10)

    private val sale = booking(BookingCategory.HONEY_SALES, 50_000, "2026-10-20", "Hofladen")
    private val jars = booking(BookingCategory.MATERIAL, 12_000, "2026-10-12", "Imkereibedarf")
    private val feed = booking(BookingCategory.FEED, 8_000, "2026-10-02")
    private val september = booking(BookingCategory.VEHICLE, 99_000, "2026-09-30")

    private fun fill() {
        bookings.bookings.value = listOf(feed, sale, jars, september)
    }

    @Test
    fun `MO-06 the list starts in the current month and shows its bookings, the newest first`() {
        fill()

        assertEquals(october, state.month)
        assertEquals(listOf("Hofladen", "Imkereibedarf", null), state.rows.map { it.description })
        assertEquals(listOf(50_000L, 12_000L, 8_000L), state.rows.map { it.amountCents })
        assertEquals(listOf(BookingType.INCOME, BookingType.EXPENSE, BookingType.EXPENSE), state.rows.map { it.type })
        assertFalse(state.loading)
    }

    @Test
    fun `MO-06 the month shows the income, the expenses and the result`() {
        fill()

        assertEquals(50_000L, state.sums.incomeCents)
        assertEquals(20_000L, state.sums.expenseCents)
        assertEquals(30_000L, state.sums.resultCents)
    }

    @Test
    fun `MO-06 the month changes with the arrows, and not beyond the current month`() {
        fill()

        assertFalse(state.canGoNext)
        viewModel.previous()
        assertEquals(YearMonth.of(2026, 9), state.month)
        assertEquals(listOf(99_000L), state.rows.map { it.amountCents })
        assertTrue(state.canGoNext)

        viewModel.next()
        assertEquals(october, state.month)
        viewModel.next()
        assertEquals(october, state.month)
    }

    @Test
    fun `MO-06 a filter chooses income, expenses or both, and one category of that type`() {
        fill()

        viewModel.setType(BookingType.EXPENSE)
        assertEquals(listOf(12_000L, 8_000L), state.rows.map { it.amountCents })

        viewModel.setCategory(BookingCategory.MATERIAL)
        assertEquals(listOf(12_000L), state.rows.map { it.amountCents })

        viewModel.setType(BookingType.INCOME)
        assertNull(state.category)
        assertEquals(listOf(50_000L), state.rows.map { it.amountCents })

        viewModel.setType(null)
        assertEquals(3, state.rows.size)
    }

    @Test
    fun `MO-06 the sums stay those of the whole month while a filter is set`() {
        fill()

        viewModel.setType(BookingType.INCOME)

        assertEquals(20_000L, state.sums.expenseCents)
    }

    @Test
    fun `MO-03 a row shows the name of its subcategory, and none once the subcategory is deleted`() {
        val sub = BookingSubcategory(testMeta(), BookingCategory.MATERIAL, "Gläser")
        bookings.subcategories.value = listOf(sub)
        bookings.bookings.value = listOf(jars.copy(subcategoryId = sub.meta.id))

        assertEquals("Gläser", state.rows.single().subcategory)

        bookings.subcategories.value = emptyList()

        assertNull(state.rows.single().subcategory)
        assertEquals(BookingCategory.MATERIAL, state.rows.single().category)
    }

    @Test
    fun `MO-06 an empty month has no rows`() {
        assertTrue(state.rows.isEmpty())
        assertFalse(state.any)
    }

    @Test
    fun `BU-13 without a connected business folder the list says so`() {
        settings.businessFolder.value = null

        assertTrue(state.folderMissing)

        settings.businessFolder.value = "content://business"
        assertFalse(state.folderMissing)
    }

    private val honey = product("Blütenhonig 500 g")
    private val batchId = java.util.UUID(0, 77)

    private fun honeySale(date: String, jars: Int = 10) = sale(honey, batchId, jars = jars, priceCents = 800, date = date)

    @Test
    fun `MO-07 SA-06 a sale is a line of income in the list with its total, marked as sale, among the bookings by date`() {
        val shopSale = honeySale("2026-10-16")
        sales.sales.value = listOf(shopSale)
        fill()

        // sale 10-16, honey sales booking 10-20 comes first, then the sale, the material and the feed
        assertEquals(listOf(null, shopSale.sale.meta.id, null, null), state.rows.map { it.saleId })
        val row = state.rows.first { it.isSale }
        assertEquals(listOf(BookingType.INCOME, BookingCategory.HONEY_SALES, 8_000L), listOf(row.type, row.category, row.amountCents))
        assertEquals(listOf(false, true, false, false), state.rows.map { it.isSale })
    }

    @Test
    fun `MO-07 the sums of the month count the sales as income`() {
        sales.sales.value = listOf(honeySale("2026-10-16"))
        fill()

        assertEquals(58_000L, state.sums.incomeCents)
        assertEquals(20_000L, state.sums.expenseCents)
        assertEquals(38_000L, state.sums.resultCents)
    }

    @Test
    fun `MO-07 a month with only a sale is not empty, and a sale of another month stays out`() {
        sales.sales.value = listOf(honeySale("2026-10-16"), honeySale("2026-09-16"))

        assertEquals(1, state.rows.size)
        assertTrue(state.any)
    }

    @Test
    fun `MO-07 the filters apply to sales, expenses hide them, income and honey sales show them`() {
        sales.sales.value = listOf(honeySale("2026-10-16"))
        fill()

        viewModel.setType(BookingType.EXPENSE)
        assertTrue(state.rows.none { it.isSale })

        viewModel.setType(BookingType.INCOME)
        assertTrue(state.rows.any { it.isSale })

        viewModel.setCategory(BookingCategory.WAX)
        assertTrue(state.rows.none { it.isSale })

        viewModel.setCategory(BookingCategory.HONEY_SALES)
        assertTrue(state.rows.any { it.isSale })
    }
}
