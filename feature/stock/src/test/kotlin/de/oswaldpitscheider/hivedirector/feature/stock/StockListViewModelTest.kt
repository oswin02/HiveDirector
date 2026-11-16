package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.stockBooking
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// ST-09, ST-10: the stock list.
class StockListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stock = FakeStockRepository()
    private val viewModel by lazy { StockListViewModel(stock) }
    private val state get() = viewModel.state.value

    private val jars = stockItem("Glas 500 g", StockKind.JARS, minimumMilli = 50_000, place = "Keller, Regal 2")
    private val lids = stockItem("Deckel", StockKind.LIDS)
    private val feed = stockItem("Apifonda", StockKind.FEED, StockUnit.KG, place = "Scheune")

    private fun fill() {
        stock.items.value = listOf(feed, lids, jars)
        stock.bookings.value = listOf(stockBooking(jars, 40_000), stockBooking(lids, 100_000), stockBooking(feed, 12_500))
    }

    @Test
    fun `ST-09 the list shows the active items by kind and name with stock, unit and place`() {
        fill()

        assertEquals(listOf("Glas 500 g", "Deckel", "Apifonda"), state.rows.map { it.name })
        assertEquals(listOf(40_000, 100_000, 12_500), state.rows.map { it.levelMilli })
        assertEquals(listOf("Keller, Regal 2", null, "Scheune"), state.rows.map { it.place })
        assertEquals(listOf(StockUnit.PIECE, StockUnit.PIECE, StockUnit.KG), state.rows.map { it.unit })
        assertFalse(state.loading)
        assertTrue(state.any)
    }

    @Test
    fun `ST-09 items of one kind are listed by name ignoring case`() {
        stock.items.value = listOf(stockItem("zange", StockKind.OTHER), stockItem("Anzug", StockKind.OTHER))

        assertEquals(listOf("Anzug", "zange"), state.rows.map { it.name })
    }

    @Test
    fun `ST-09 the list can be searched by name and place, ignoring case`() {
        fill()

        viewModel.search("keller")
        assertEquals(listOf("Glas 500 g"), state.rows.map { it.name })

        viewModel.search("DECK")
        assertEquals(listOf("Deckel"), state.rows.map { it.name })

        viewModel.search("scheune")
        assertEquals(listOf("Apifonda"), state.rows.map { it.name })
        assertTrue(state.any)
    }

    @Test
    fun `ST-09 items at or below their minimum are marked and can be filtered`() {
        fill()

        assertEquals(listOf(true, false, false), state.rows.map { it.low })

        viewModel.setOnlyLow(true)

        assertEquals(listOf("Glas 500 g"), state.rows.map { it.name })
    }

    @Test
    fun `ST-08 an item with a negative stock is marked`() {
        stock.items.value = listOf(lids)
        stock.bookings.value = listOf(stockBooking(lids, -2_000))

        assertTrue(state.rows.single().negative)
    }

    @Test
    fun `ST-09 inactive items are hidden until asked for`() {
        stock.items.value = listOf(jars, lids.copy(active = false))

        assertEquals(listOf("Glas 500 g"), state.rows.map { it.name })

        viewModel.setShowInactive(true)

        assertEquals(listOf("Glas 500 g", "Deckel"), state.rows.map { it.name })
        assertEquals(listOf(true, false), state.rows.map { it.active })
    }

    @Test
    fun `ST-10 the number of active items at or below their minimum is counted`() {
        fill()
        stock.items.value = stock.items.value + stockItem("Futter leer", StockKind.FEED, StockUnit.KG, minimumMilli = 1_000) +
            stockItem("Alt", StockKind.OTHER, minimumMilli = 1_000, active = false)

        assertEquals(2, state.lowCount)
    }

    @Test
    fun `ST-09 without items the list is empty and says so`() {
        assertFalse(state.any)
        assertEquals(emptyList<StockRow>(), state.rows)
    }
}
