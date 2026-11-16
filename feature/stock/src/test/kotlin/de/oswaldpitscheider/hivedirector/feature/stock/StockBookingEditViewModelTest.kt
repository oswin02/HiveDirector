package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.stockBooking
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// ST-03, ST-05: bookings of an item by hand, and counting.
class StockBookingEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stock = FakeStockRepository()
    private val jars = stockItem("Glas 500 g")
    private val feed = stockItem("Futter", unit = StockUnit.KG)

    init {
        stock.items.value = listOf(jars, feed)
        stock.bookings.value = listOf(stockBooking(jars, 236_000))
    }

    private fun viewModel(item: UUID = jars.meta.id, id: UUID? = null) = StockBookingEditViewModel(item, id, stock, TEST_CLOCK, TEST_ZONE)

    private fun StockBookingEditViewModel.type(quantity: String, mode: BookingMode = BookingMode.IN) {
        setMode(mode)
        update(state.value.form.copy(quantity = quantity))
    }

    @Test
    fun `ST-05 a new booking is for today, in, with the reason purchase`() {
        val form = viewModel().state.value.form

        assertEquals(listOf(BookingMode.IN, TODAY, StockReason.PURCHASE, ""), listOf(form.mode, form.date, form.reason, form.quantity))
    }

    @Test
    fun `ST-05 changing the direction suggests the matching reason`() {
        val viewModel = viewModel()

        viewModel.setMode(BookingMode.OUT)
        assertEquals(StockReason.USE, viewModel.state.value.form.reason)

        viewModel.setMode(BookingMode.COUNT)
        assertEquals(StockReason.CORRECTION, viewModel.state.value.form.reason)

        viewModel.setMode(BookingMode.IN)
        assertEquals(StockReason.PURCHASE, viewModel.state.value.form.reason)
    }

    @Test
    fun `ST-05 a booking in adds the quantity, one out takes it away, and the screen closes`() {
        val viewModel = viewModel()
        viewModel.type("240")
        viewModel.save()
        assertEquals(240_000, stock.bookings.value.last().quantityMilli)
        assertTrue(viewModel.state.value.closed)

        val out = viewModel()
        out.type("4", BookingMode.OUT)
        out.save()
        assertEquals(listOf(-4_000, StockReason.USE), stock.bookings.value.last().let { listOf(it.quantityMilli, it.reason) })
    }

    @Test
    fun `ST-03 the quantity of an item in kilograms has three decimals, in pieces it is whole`() {
        val kg = viewModel(feed.meta.id)
        kg.type("2,5")
        kg.save()
        assertEquals(2_500, stock.bookings.value.last().quantityMilli)

        val pieces = viewModel()
        pieces.type("2,5")
        pieces.save()
        assertEquals(mapOf(BookingField.QUANTITY to ValidationError.QUANTITY_NOT_WHOLE), pieces.state.value.errors)
        assertFalse(pieces.state.value.closed)
    }

    @Test
    fun `ST-05 an empty or zero quantity and a date in the future are refused at their field`() {
        val viewModel = viewModel()

        viewModel.type("")
        viewModel.save()
        assertEquals(mapOf(BookingField.QUANTITY to ValidationError.AMOUNT_MISSING), viewModel.state.value.errors)

        viewModel.type("0")
        viewModel.save()
        assertEquals(mapOf(BookingField.QUANTITY to ValidationError.QUANTITY_ZERO), viewModel.state.value.errors)

        viewModel.update(viewModel.state.value.form.copy(quantity = "5", date = TODAY.plusDays(1)))
        viewModel.save()
        assertEquals(mapOf(BookingField.DATE to ValidationError.DATE_IN_FUTURE), viewModel.state.value.errors)
    }

    @Test
    fun `ST-05 counting books the difference to the counted stock as a correction`() {
        val viewModel = viewModel()

        viewModel.type("230", BookingMode.COUNT)
        viewModel.save()

        val booking = stock.bookings.value.last()
        assertEquals(listOf(-6_000, StockReason.CORRECTION), listOf(booking.quantityMilli, booking.reason))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `ST-05 counting more than the stock books the surplus, and a count of zero is allowed`() {
        val more = viewModel()
        more.type("240", BookingMode.COUNT)
        more.save()
        assertEquals(4_000, stock.bookings.value.last().quantityMilli)

        val zero = viewModel()
        zero.type("0", BookingMode.COUNT)
        zero.save()
        assertEquals(-240_000, stock.bookings.value.last().quantityMilli)
    }

    @Test
    fun `ST-05 a count that equals the stock books nothing`() {
        val before = stock.bookings.value
        val viewModel = viewModel()

        viewModel.type("236", BookingMode.COUNT)
        viewModel.save()

        assertEquals(before, stock.bookings.value)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `ST-05 a booking is loaded with its direction and quantity, changed and deleted`() {
        val booking = stockBooking(jars, -4_000, reason = StockReason.USE)
        stock.bookings.value = stock.bookings.value + booking
        val viewModel = viewModel(id = booking.meta.id)

        val form = viewModel.state.value.form
        assertEquals(listOf(BookingMode.OUT, "4", StockReason.USE), listOf(form.mode, form.quantity, form.reason))
        assertFalse(viewModel.state.value.isNew)

        viewModel.update(form.copy(quantity = "6"))
        viewModel.save()
        assertEquals(-6_000, stock.bookings.value.first { it.meta.id == booking.meta.id }.quantityMilli)

        val again = viewModel(id = booking.meta.id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.confirmDelete()
        assertEquals(listOf(236_000), stock.bookings.value.map { it.quantityMilli })
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `ST-05 counting is not offered for an existing booking`() {
        val booking = stockBooking(jars, 1_000)
        stock.bookings.value = stock.bookings.value + booking

        assertFalse(viewModel(id = booking.meta.id).state.value.canCount)
        assertTrue(viewModel().state.value.canCount)
    }

    @Test
    fun `ST-05 the screen shows the item and its stock, and closes when the item is gone`() {
        assertEquals(listOf("Glas 500 g", 236_000), viewModel().state.value.let { listOf(it.summary?.item?.name, it.summary?.levelMilli) })
        assertTrue(viewModel(UUID(0, 999)).state.value.closed)
    }
}
