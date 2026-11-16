package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.stockBooking
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// ST-04, ST-11, ST-12: the page of an item.
class StockItemViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stock = FakeStockRepository()
    private val jars = stockItem("Glas 500 g", StockKind.JARS, minimumMilli = 50_000)
    private val batch = UUID(0, 77)

    private fun viewModel(id: UUID = jars.meta.id) = StockItemViewModel(id, stock)

    private fun fill() {
        stock.items.value = listOf(jars)
        stock.bookings.value = listOf(stockBooking(jars, 240_000, "2026-10-01"))
        stock.fillings.value = listOf(HarvestFilling(testMeta(), batch, LocalDate.parse("2026-10-20"), 40, jarItemId = jars.meta.id))
        stock.batchCodes.value = mapOf(batch to "2026-10-A")
    }

    @Test
    fun `ST-04 the page shows the item with its calculated stock`() {
        fill()

        val state = viewModel().state.value

        assertEquals("Glas 500 g", state.summary?.item?.name)
        assertEquals(200_000, state.summary?.levelMilli)
        assertFalse(state.loading)
    }

    @Test
    fun `ST-11 the history shows bookings and fillings newest first, a filling with its batch`() {
        fill()

        val history = viewModel().state.value.history

        assertEquals(2, history.size)
        assertTrue(history[0].entry is StockEntry.Filling)
        assertEquals("2026-10-A", history[0].batchCode)
        assertTrue(history[1].entry is StockEntry.Manual)
    }

    @Test
    fun `ST-12 deleting asks first and says how many bookings go with the item`() {
        fill()
        stock.bookings.value = stock.bookings.value + stockBooking(jars, -1_000, reason = de.oswaldpitscheider.hivedirector.core.model.StockReason.USE)
        val viewModel = viewModel()

        viewModel.requestDelete()
        assertEquals(2, viewModel.state.value.confirmingDeleteBookings)

        viewModel.dismissDelete()
        assertNull(viewModel.state.value.confirmingDeleteBookings)
        assertEquals(emptyList<UUID>(), stock.deletedItems)
    }

    @Test
    fun `ST-12 confirming deletes the item, and the page closes`() {
        fill()
        val viewModel = viewModel()

        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertEquals(listOf(jars.meta.id), stock.deletedItems)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `ST-01 an item can be marked inactive and active again`() {
        fill()
        val viewModel = viewModel()

        viewModel.setActive(false)
        assertFalse(stock.items.value.single().active)

        viewModel.setActive(true)
        assertTrue(stock.items.value.single().active)
    }

    @Test
    fun `ST-12 an item that is gone closes the page`() {
        val viewModel = viewModel(UUID(0, 999))

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `ST-12 the history marks a booking an expense made`() {
        fill()
        stock.fromExpense += stock.bookings.value.single().meta.id

        val history = viewModel().state.value.history

        assertEquals(listOf(false, true), history.map { it.fromExpense })
    }
}

