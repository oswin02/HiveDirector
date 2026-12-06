package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomStockRepository
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The cases every [StockRepository] must pass, the fake as well as Room (ADR 0120): items and bookings. The stock a filling
 * takes out is calculated from the harvest and stays in the Room test.
 */
abstract class StockContract {
    protected abstract fun repository(): StockRepository

    private val stock by lazy { repository() }

    private suspend fun item(name: String = "Glas 500 g", kind: StockKind = StockKind.JARS, unit: StockUnit = StockUnit.PIECE, minimum: Int? = null): StockItem =
        (stock.createItem(StockItemInput(name, kind, unit, minimum)) as WriteResult.Saved).value

    private suspend fun book(item: StockItem, milli: Int, reason: StockReason = StockReason.PURCHASE): StockBooking =
        (stock.book(StockBookingInput(item.meta.id, TODAY, milli, reason)) as WriteResult.Saved).value

    private suspend fun level(item: StockItem) = stock.observeItem(item.meta.id).first()?.levelMilli

    @Test
    fun `ST-01 an item is saved, listed by name ignoring case and changed`() = runTest {
        item("deckel", StockKind.LIDS)
        val jars = item("Glas 500 g", minimum = 50_000)

        assertEquals(listOf("deckel", "Glas 500 g"), stock.observeSummaries().first().map { it.item.name })

        val changed = (stock.updateItem(jars.meta.id, StockItemInput("Glas 500 g blau", StockKind.JARS, StockUnit.PIECE, 10_000, "Keller")) as WriteResult.Saved).value

        assertEquals(listOf("Keller", 10_000), listOf(changed.place, changed.minimumMilli))
        assertEquals(changed, stock.observeItem(jars.meta.id).first()?.item)
    }

    @Test
    fun `ST-01 an invalid item is rejected, and a name another item has is taken, ignoring case`() = runTest {
        item("Glas 500 g")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), stock.createItem(StockItemInput(" ", StockKind.JARS, StockUnit.PIECE)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_NAME_TAKEN)), stock.createItem(StockItemInput("GLAS 500 g", StockKind.JARS, StockUnit.PIECE)))
        assertEquals(1, stock.observeSummaries().first().size)
    }

    @Test
    fun `ST-01 an item may keep its own name, and the name of a deleted item is free again`() = runTest {
        val jars = item("Glas")
        assertTrue(stock.updateItem(jars.meta.id, StockItemInput("Glas", StockKind.JARS, StockUnit.PIECE, 1_000)) is WriteResult.Saved)
        val other = item("Deckel", StockKind.LIDS)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_NAME_TAKEN)), stock.updateItem(other.meta.id, StockItemInput("glas", StockKind.LIDS, StockUnit.PIECE)))

        stock.deleteItem(jars.meta.id)

        assertTrue(stock.createItem(StockItemInput("Glas", StockKind.JARS, StockUnit.PIECE)) is WriteResult.Saved)
    }

    @Test
    fun `ST-01 an inactive item stays in the list and keeps its history`() = runTest {
        val jars = item()
        book(jars, 10_000)

        val off = (stock.setActive(jars.meta.id, false) as WriteResult.Saved).value

        assertFalse(off.active)
        assertEquals(10_000, level(jars))
        assertEquals(1, stock.observeHistory(jars.meta.id).first().size)
        assertTrue((stock.setActive(jars.meta.id, true) as WriteResult.Saved).value.active)
    }

    @Test
    fun `ST-02 kind and unit do not change after a booking`() = runTest {
        val jars = item()
        book(jars, 10_000)

        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_KIND_LOCKED)), stock.updateItem(jars.meta.id, StockItemInput("Glas", StockKind.LIDS, StockUnit.PIECE)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_KIND_LOCKED)), stock.updateItem(jars.meta.id, StockItemInput("Glas", StockKind.JARS, StockUnit.KG)))
        assertTrue(stock.updateItem(jars.meta.id, StockItemInput("Glas neu", StockKind.JARS, StockUnit.PIECE)) is WriteResult.Saved)
    }

    @Test
    fun `ST-02 an item without bookings may still change its kind and unit`() = runTest {
        val feed = item("Futter", StockKind.OTHER, StockUnit.PIECE)

        val changed = (stock.updateItem(feed.meta.id, StockItemInput("Futter", StockKind.FEED, StockUnit.KG)) as WriteResult.Saved).value

        assertEquals(listOf(StockKind.FEED, StockUnit.KG), listOf(changed.kind, changed.unit))
    }

    @Test
    fun `ST-05 a booking changes the stock, and an invalid one or one of a missing item is rejected`() = runTest {
        val jars = item()

        book(jars, 240_000)
        book(jars, -4_000, StockReason.USE)

        assertEquals(236_000, level(jars))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUANTITY_ZERO)), stock.book(StockBookingInput(jars.meta.id, TODAY, 0, StockReason.USE)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUANTITY_NOT_WHOLE)), stock.book(StockBookingInput(jars.meta.id, TODAY, 1_500, StockReason.USE)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND)), stock.book(StockBookingInput(UUID(0, 999), TODAY, 1_000, StockReason.USE)))
        assertEquals(236_000, level(jars))
    }

    @Test
    fun `ST-05 a booking is changed and deleted, and the stock follows`() = runTest {
        val jars = item()
        val purchase = book(jars, 10_000)

        val changed = (stock.updateBooking(purchase.meta.id, StockBookingInput(jars.meta.id, TODAY, 8_000, StockReason.PURCHASE, "Lieferung")) as WriteResult.Saved).value
        assertEquals(8_000, changed.quantityMilli)
        assertEquals(changed, stock.observeBooking(purchase.meta.id).first())
        assertEquals(8_000, level(jars))

        assertEquals(WriteResult.Saved(Unit), stock.deleteBooking(purchase.meta.id))
        assertEquals(0, level(jars))
        assertNull(stock.observeBooking(purchase.meta.id).first())
        assertEquals(WriteResult.NotFound, stock.deleteBooking(purchase.meta.id))
        assertEquals(WriteResult.NotFound, stock.updateBooking(purchase.meta.id, StockBookingInput(jars.meta.id, TODAY, 1_000, StockReason.PURCHASE)))
    }

    @Test
    fun `ST-08 the stock may become negative and nothing is blocked`() = runTest {
        val jars = item()

        book(jars, -5_000, StockReason.USE)

        assertEquals(-5_000, level(jars))
        assertTrue(stock.observeItem(jars.meta.id).first()!!.negative)
    }

    @Test
    fun `ST-09 an item at or below its minimum is low`() = runTest {
        val jars = item(minimum = 10_000)

        book(jars, 10_000)
        assertTrue(stock.observeItem(jars.meta.id).first()!!.low)

        book(jars, 1_000)
        assertFalse(stock.observeItem(jars.meta.id).first()!!.low)
    }

    @Test
    fun `ST-11 the history lists the bookings newest first`() = runTest {
        val jars = item()
        stock.book(StockBookingInput(jars.meta.id, TODAY.minusDays(5), 1_000, StockReason.PURCHASE))
        stock.book(StockBookingInput(jars.meta.id, TODAY.minusDays(1), 2_000, StockReason.PURCHASE))

        val history = stock.observeHistory(jars.meta.id).first()

        assertEquals(2, history.size)
        assertEquals(listOf(TODAY.minusDays(1), TODAY.minusDays(5)), history.map { (it.entry as de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry.Manual).booking.date })
    }

    @Test
    fun `ST-12 deleting an item deletes its bookings with it, and the other items keep theirs`() = runTest {
        val jars = item()
        val lids = item("Deckel", StockKind.LIDS)
        val gone = book(jars, 10_000)
        val kept = book(lids, 5_000)

        assertEquals(WriteResult.Saved(Unit), stock.deleteItem(jars.meta.id))

        assertNull(stock.observeItem(jars.meta.id).first())
        assertNull(stock.observeBooking(gone.meta.id).first())
        assertEquals(kept, stock.observeBooking(kept.meta.id).first())
        assertEquals(WriteResult.NotFound, stock.deleteItem(jars.meta.id))
    }
}

class FakeStockContractTest : StockContract() {
    override fun repository(): StockRepository = FakeStockRepository()
}

@RunWith(AndroidJUnit4::class)
class RoomStockContractTest : StockContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): StockRepository = RoomStockRepository(env.db, env.clock, env.ids, env.devices) { env.zone }
}
