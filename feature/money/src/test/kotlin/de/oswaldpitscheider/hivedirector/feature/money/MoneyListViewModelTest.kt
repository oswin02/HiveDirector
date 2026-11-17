package de.oswaldpitscheider.hivedirector.feature.money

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
    private val viewModel by lazy { MoneyListViewModel(bookings, settings, TEST_CLOCK, TEST_ZONE, FakeNoExporter) }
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
        assertEquals(listOf(50_000, 12_000, 8_000), state.rows.map { it.amountCents })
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
        assertEquals(listOf(99_000), state.rows.map { it.amountCents })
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
        assertEquals(listOf(12_000, 8_000), state.rows.map { it.amountCents })

        viewModel.setCategory(BookingCategory.MATERIAL)
        assertEquals(listOf(12_000), state.rows.map { it.amountCents })

        viewModel.setType(BookingType.INCOME)
        assertNull(state.category)
        assertEquals(listOf(50_000), state.rows.map { it.amountCents })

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
}
