package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.customer
import de.oswaldpitscheider.hivedirector.core.testing.product
import de.oswaldpitscheider.hivedirector.core.testing.sale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.YearMonth
import java.util.UUID

// SA-07, BU-13: the sales of a month.
class SalesListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val sales = FakeSaleRepository()
    private val customers = FakeCustomerRepository()
    private val settings = FakeSettingsRepository().apply { businessFolder.value = "content://business" }
    private val viewModel by lazy { SalesListViewModel(sales, customers, settings, TEST_CLOCK, TEST_ZONE) }
    private val state get() = viewModel.state.value

    private val honey = product("Blütenhonig 500 g")
    private val batchId = UUID(0, 77)
    private val shop = customer("Hofladen", retailer = true)
    private val anna = customer("Anna")

    private fun fill() {
        customers.customers.value = listOf(shop, anna)
        sales.sales.value = listOf(
            sale(honey, batchId, jars = 10, priceCents = 800, date = "2026-10-20", customerId = shop.meta.id),
            sale(honey, batchId, jars = 2, priceCents = 900, date = "2026-10-05"),
            sale(honey, batchId, jars = 1, priceCents = 900, date = "2026-09-30", customerId = anna.meta.id),
        )
    }

    @Test
    fun `SA-07 the list starts in the current month and shows its sales, the newest first, with total and customer`() {
        fill()

        assertEquals(YearMonth.of(2026, 10), state.month)
        assertEquals(listOf(8_000L, 1_800L), state.rows.map { it.totalCents })
        assertEquals(listOf("Hofladen", null), state.rows.map { it.customerName })
        assertEquals(listOf(1, 1), state.rows.map { it.lineCount })
        assertFalse(state.loading)
    }

    @Test
    fun `SA-07 the month shows the sum of its sales`() {
        fill()

        assertEquals(9_800L, state.sumCents)
    }

    @Test
    fun `SA-07 the month changes with the arrows, and not beyond the current month`() {
        fill()

        assertFalse(state.canGoNext)
        viewModel.previous()
        assertEquals(YearMonth.of(2026, 9), state.month)
        assertEquals(listOf(900L), state.rows.map { it.totalCents })
        assertTrue(state.canGoNext)
        viewModel.next()
        viewModel.next()
        assertEquals(YearMonth.of(2026, 10), state.month)
    }

    @Test
    fun `SA-07 a filter chooses one customer, and the sum stays that of the month`() {
        fill()

        viewModel.setCustomer(shop.meta.id)

        assertEquals(listOf(8_000L), state.rows.map { it.totalCents })
        assertEquals(shop.meta.id, state.customerId)
        assertEquals(9_800L, state.sumCents)
        viewModel.setCustomer(null)
        assertEquals(2, state.rows.size)
    }

    @Test
    fun `SA-07 the customers to filter by are all of them by name`() {
        fill()

        assertEquals(listOf(anna.meta.id to "Anna", shop.meta.id to "Hofladen"), state.customers)
    }

    @Test
    fun `SA-13 a sale of a deleted customer shows that the customer is deleted, not another name`() {
        sales.sales.value = listOf(sale(honey, batchId, jars = 1, priceCents = 800, date = "2026-10-20", customerId = UUID(0, 999)))

        val row = state.rows.single()

        assertNull(row.customerName)
        assertTrue(row.customerDeleted)
    }

    @Test
    fun `SA-07 an empty month says so`() {
        assertTrue(state.rows.isEmpty())
        assertFalse(state.any)
        assertEquals(0L, state.sumCents)
    }

    @Test
    fun `BU-13 without a connected business folder the list says so`() {
        settings.businessFolder.value = null

        assertTrue(state.folderMissing)
        settings.businessFolder.value = "content://business"
        assertFalse(state.folderMissing)
    }
}
