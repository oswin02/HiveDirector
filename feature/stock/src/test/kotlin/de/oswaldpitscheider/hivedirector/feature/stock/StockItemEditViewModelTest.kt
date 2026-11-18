package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.stockBooking
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// ST-01 to ST-03: adding and changing an item.
class StockItemEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stock = FakeStockRepository()

    private fun viewModel(id: UUID? = null) = StockItemEditViewModel(id, stock)

    private fun StockItemEditViewModel.fill(name: String = "Glas 500 g", kind: StockKind? = StockKind.JARS, unit: StockUnit? = StockUnit.PIECE, minimum: String = "") =
        update(StockItemForm(name, kind, unit, minimum, place = " Keller ", notes = ""))

    @Test
    fun `ST-01 an item is added with kind, unit, minimum and place, and the screen closes`() {
        val viewModel = viewModel()

        viewModel.fill(minimum = "50")
        viewModel.save()

        val item = stock.items.value.single()
        assertEquals(listOf("Glas 500 g", StockKind.JARS, StockUnit.PIECE, 50_000, "Keller"), listOf(item.name, item.kind, item.unit, item.minimumMilli, item.place))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `ST-01 an empty name, kind and unit are refused with a message at their field`() {
        val viewModel = viewModel()

        viewModel.fill(name = " ", kind = null, unit = null)
        viewModel.save()

        assertEquals(
            mapOf(StockItemField.NAME to ValidationError.NAME_MISSING, StockItemField.KIND to ValidationError.KIND_MISSING, StockItemField.UNIT to ValidationError.UNIT_MISSING),
            viewModel.state.value.errors,
        )
        assertFalse(viewModel.state.value.closed)
        assertEquals(emptyList<Any>(), stock.items.value)
    }

    @Test
    fun `ST-03 the minimum is optional, a whole number in pieces and never text`() {
        val viewModel = viewModel()

        viewModel.fill(minimum = "2,5")
        viewModel.save()
        assertEquals(mapOf(StockItemField.MINIMUM to ValidationError.QUANTITY_NOT_WHOLE), viewModel.state.value.errors)

        viewModel.fill(minimum = "viel")
        viewModel.save()
        assertEquals(mapOf(StockItemField.MINIMUM to ValidationError.NUMBER_INVALID_FORMAT), viewModel.state.value.errors)

        viewModel.fill(minimum = "")
        viewModel.save()
        assertNull(stock.items.value.single().minimumMilli)
    }

    @Test
    fun `ST-01 a name another item has is refused at the name`() {
        stock.items.value = listOf(stockItem("Glas 500 g"))
        val viewModel = viewModel()

        viewModel.fill(name = "glas 500 G")
        viewModel.save()

        assertEquals(mapOf(StockItemField.NAME to ValidationError.STOCK_NAME_TAKEN), viewModel.state.value.errors)
    }

    @Test
    fun `ST-01 an item is loaded into the form and changed`() {
        val item = stockItem("Futter", StockKind.FEED, StockUnit.KG, minimumMilli = 2_500, place = "Scheune")
        stock.items.value = listOf(item)
        val viewModel = viewModel(item.meta.id)

        val separator = java.text.DecimalFormatSymbols.getInstance().decimalSeparator
        assertEquals(StockItemForm("Futter", StockKind.FEED, StockUnit.KG, "2${separator}5", "Scheune", ""), viewModel.state.value.form)

        viewModel.update(viewModel.state.value.form.copy(name = "Sirup", minimum = "5"))
        viewModel.save()

        assertEquals(listOf("Sirup", 5_000), stock.items.value.single().let { listOf(it.name, it.minimumMilli) })
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `ST-02 the kind and the unit of an item with bookings cannot change, the message is at both pickers`() {
        val item = stockItem("Glas")
        stock.items.value = listOf(item)
        stock.bookings.value = listOf(stockBooking(item, 1_000))
        val viewModel = viewModel(item.meta.id)

        viewModel.update(viewModel.state.value.form.copy(kind = StockKind.LIDS))
        viewModel.save()

        assertEquals(mapOf(StockItemField.KIND to ValidationError.STOCK_KIND_LOCKED), viewModel.state.value.errors)
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `ST-01 LF-23 an item is marked inactive and active again in its form, not on its page`() {
        val item = stockItem("Glas")
        stock.items.value = listOf(item)

        val edit = viewModel(item.meta.id)
        assertTrue(edit.state.value.form.active)
        edit.update(edit.state.value.form.copy(active = false))
        edit.save()
        assertFalse(stock.items.value.single().active)

        val again = viewModel(item.meta.id)
        assertFalse(again.state.value.form.active)
        again.update(again.state.value.form.copy(active = true))
        again.save()
        assertTrue(stock.items.value.single().active)
    }

    @Test
    fun `ST-12 LF-13 deleting is in the form, asks first and says how many bookings go with the item`() {
        val item = stockItem("Glas")
        stock.items.value = listOf(item)
        stock.bookings.value = listOf(stockBooking(item, 240_000), stockBooking(item, -1_000, reason = de.oswaldpitscheider.hivedirector.core.model.StockReason.USE))
        val edit = viewModel(item.meta.id)

        edit.requestDelete()
        assertEquals(2, edit.state.value.confirmingDeleteBookings)
        edit.dismissDelete()
        assertNull(edit.state.value.confirmingDeleteBookings)
        assertEquals(emptyList<UUID>(), stock.deletedItems)

        edit.requestDelete()
        edit.confirmDelete()

        assertEquals(listOf(item.meta.id), stock.deletedItems)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `ST-01 an item that is gone closes the screen`() {
        assertTrue(viewModel(UUID(0, 999)).state.value.closed)
    }
}
