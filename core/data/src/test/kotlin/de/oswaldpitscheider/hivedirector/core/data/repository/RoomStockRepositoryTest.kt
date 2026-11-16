package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// ST-01 to ST-08, ST-11, ST-12: the stock in the database.
@RunWith(AndroidJUnit4::class)
class RoomStockRepositoryTest : DatabaseTest() {

    private val stock by lazy { RoomStockRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val fillings by lazy { RoomHarvestFillingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private val day = LocalDate.of(2026, 6, 15)

    private suspend fun item(name: String = "Glas 500 g", kind: StockKind = StockKind.JARS, unit: StockUnit = StockUnit.PIECE, minimum: Int? = null): StockItem =
        (stock.createItem(StockItemInput(name, kind, unit, minimum)) as WriteResult.Saved).value

    private suspend fun book(item: StockItem, milli: Int, reason: StockReason = StockReason.PURCHASE): StockBooking =
        (stock.book(StockBookingInput(item.meta.id, day, milli, reason)) as WriteResult.Saved).value

    private suspend fun batch(code: String = "L26A01"): HarvestBatch = (harvest.createBatch(HarvestBatchInput(code, day)) as WriteResult.Saved).value

    private suspend fun fill(batch: HarvestBatch, jars: String, jar: StockItem? = null, lid: StockItem? = null) =
        fillings.create(HarvestFillingInput(batch.meta.id, day, jars, jarItemId = jar?.meta?.id, lidItemId = lid?.meta?.id)) as WriteResult.Saved

    @Test
    fun `ST-01 an item is saved with version 1, listed by name ignoring case and changed`() = runTest {
        val lids = item("deckel", StockKind.LIDS)
        val jars = item("Glas 500 g", minimum = 50_000)

        assertEquals(1, jars.meta.version)
        assertEquals(listOf("deckel", "Glas 500 g").sortedBy { it.lowercase() }, stock.observeSummaries().first().map { it.item.name })

        later()
        val changed = (stock.updateItem(jars.meta.id, StockItemInput("Glas 500 g blau", StockKind.JARS, StockUnit.PIECE, 10_000, "Keller")) as WriteResult.Saved).value
        assertEquals(listOf(2, "Keller", 10_000), listOf(changed.meta.version, changed.place, changed.minimumMilli))
        assertEquals(lids.meta.id, stock.observeSummaries().first().first { it.item.kind == StockKind.LIDS }.item.meta.id)
    }

    @Test
    fun `ST-01 an invalid item is rejected, and a name another live item has is taken, ignoring case`() = runTest {
        item("Glas 500 g")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), stock.createItem(StockItemInput(" ", StockKind.JARS, StockUnit.PIECE)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_NAME_TAKEN)), stock.createItem(StockItemInput("GLAS 500 g", StockKind.JARS, StockUnit.PIECE)))
        assertEquals(1, stock.observeSummaries().first().size)
    }

    @Test
    fun `ST-01 an item may keep its own name, and the name of a deleted item is free again`() = runTest {
        val jars = item("Glas")
        assertTrue(stock.updateItem(jars.meta.id, StockItemInput("Glas", StockKind.JARS, StockUnit.PIECE, 1_000)) is WriteResult.Saved)

        stock.deleteItem(jars.meta.id)

        assertTrue(stock.createItem(StockItemInput("Glas", StockKind.JARS, StockUnit.PIECE)) is WriteResult.Saved)
    }

    @Test
    fun `ST-01 an inactive item stays in the list and keeps its history`() = runTest {
        val jars = item()
        book(jars, 10_000)
        later()

        val off = (stock.setActive(jars.meta.id, false) as WriteResult.Saved).value

        assertFalse(off.active)
        assertEquals(10_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertEquals(1, stock.observeHistory(jars.meta.id).first().size)
    }

    @Test
    fun `ST-02 kind and unit do not change after a booking or a filling`() = runTest {
        val jars = item()
        val withFilling = item("Deckel", StockKind.LIDS)
        book(jars, 10_000)
        fill(batch(), "4", lid = withFilling)

        fun input(name: String, kind: StockKind, unit: StockUnit) = StockItemInput(name, kind, unit)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_KIND_LOCKED)), stock.updateItem(jars.meta.id, input("Glas", StockKind.LIDS, StockUnit.PIECE)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_KIND_LOCKED)), stock.updateItem(jars.meta.id, input("Glas", StockKind.JARS, StockUnit.KG)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_KIND_LOCKED)), stock.updateItem(withFilling.meta.id, input("Deckel", StockKind.LABELS, StockUnit.PIECE)))
        assertTrue(stock.updateItem(jars.meta.id, input("Glas neu", StockKind.JARS, StockUnit.PIECE)) is WriteResult.Saved)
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

        assertEquals(236_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.QUANTITY_ZERO)),
            stock.book(StockBookingInput(jars.meta.id, day, 0, StockReason.USE)),
        )
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.QUANTITY_NOT_WHOLE)),
            stock.book(StockBookingInput(jars.meta.id, day, 1_500, StockReason.USE)),
        )
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND)),
            stock.book(StockBookingInput(UUID(0, 999), day, 1_000, StockReason.USE)),
        )
    }

    @Test
    fun `ST-05 a booking is changed and deleted, and the stock follows`() = runTest {
        val jars = item()
        val purchase = book(jars, 10_000)
        later()

        val changed = (stock.updateBooking(purchase.meta.id, StockBookingInput(jars.meta.id, day, 8_000, StockReason.PURCHASE, "Lieferung")) as WriteResult.Saved).value
        assertEquals(listOf(2, 8_000), listOf(changed.meta.version, changed.quantityMilli))
        assertEquals(8_000, stock.observeItem(jars.meta.id).first()?.levelMilli)

        stock.deleteBooking(purchase.meta.id)
        assertEquals(0, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertNull(stock.observeBooking(purchase.meta.id).first())
    }

    @Test
    fun `ST-04 ST-06 a filling takes its jars, lids and labels out of the items that it names, and changing or deleting it gives them back`() = runTest {
        val jars = item("Glas")
        val lids = item("Deckel", StockKind.LIDS)
        book(jars, 100_000)
        book(lids, 100_000)
        val b = batch()

        val filling = fill(b, "40", jar = jars, lid = lids).value
        assertEquals(60_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertEquals(60_000, stock.observeItem(lids.meta.id).first()?.levelMilli)

        fillings.update(filling.meta.id, HarvestFillingInput(b.meta.id, day, "10", jarItemId = jars.meta.id))
        assertEquals(90_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertEquals(100_000, stock.observeItem(lids.meta.id).first()?.levelMilli)

        fillings.delete(filling.meta.id)
        assertEquals(100_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
    }

    @Test
    fun `ST-08 the stock may become negative and nothing is blocked`() = runTest {
        val jars = item()

        assertTrue(fill(batch(), "40", jar = jars).value.jars == 40)

        val summary = stock.observeItem(jars.meta.id).first()!!
        assertEquals(-40_000, summary.levelMilli)
        assertTrue(summary.negative)
    }

    @Test
    fun `ST-09 an item at or below its minimum is low`() = runTest {
        val jars = item(minimum = 50_000)
        book(jars, 60_000)
        assertFalse(stock.observeItem(jars.meta.id).first()!!.low)

        book(jars, -10_000, StockReason.USE)

        assertTrue(stock.observeItem(jars.meta.id).first()!!.low)
    }

    @Test
    fun `ST-06 a filling names only live items of the matching kind`() = runTest {
        val jars = item("Glas")
        val lids = item("Deckel", StockKind.LIDS)
        val b = batch()

        fun input(jar: UUID? = null, lid: UUID? = null, label: UUID? = null) =
            HarvestFillingInput(b.meta.id, day, "4", jarItemId = jar, lidItemId = lid, labelItemId = label)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_KIND_MISMATCH)), fillings.create(input(jar = lids.meta.id)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_KIND_MISMATCH)), fillings.create(input(label = jars.meta.id)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND)), fillings.create(input(jar = UUID(0, 999))))
        assertTrue(fillings.create(input(jar = jars.meta.id, lid = lids.meta.id)) is WriteResult.Saved)
    }

    @Test
    fun `ST-12 a filling whose item is deleted can still be saved with that item, and the item is gone from the stock`() = runTest {
        val jars = item("Glas")
        val b = batch()
        val filling = fill(b, "4", jar = jars).value
        stock.deleteItem(jars.meta.id)
        later()

        val again = fillings.update(filling.meta.id, HarvestFillingInput(b.meta.id, day, "5", jarItemId = jars.meta.id))

        assertEquals(5, (again as WriteResult.Saved).value.jars)
        assertEquals(jars.meta.id, again.value.jarItemId)
        assertNull(stock.observeItem(jars.meta.id).first())
    }

    @Test
    fun `ST-11 the history lists bookings and fillings newest first with the batch code of a filling`() = runTest {
        val jars = item()
        book(jars, 100_000)
        later()
        val b = batch("L26A07")
        fill(b, "40", jar = jars)

        val history = stock.observeHistory(jars.meta.id).first()

        assertEquals(2, history.size)
        assertTrue(history[0].entry is StockEntry.Filling || history[1].entry is StockEntry.Filling)
        assertEquals("L26A07", history.first { it.entry is StockEntry.Filling }.batchCode)
        assertNull(history.first { it.entry is StockEntry.Manual }.batchCode)
    }

    @Test
    fun `ST-06 the items of the latest filling that names any are offered for the next one`() = runTest {
        val jars = item("Glas")
        val lids = item("Deckel", StockKind.LIDS)
        val b = batch()
        assertNull(stock.observeLastFillingItems().first())

        fill(b, "10", jar = jars, lid = lids)
        later()
        fill(b, "5")

        assertEquals(FillingStockItems(jars.meta.id, lids.meta.id, null), stock.observeLastFillingItems().first())
    }

    @Test
    fun `ST-12 deleting an item deletes its bookings with it, and the other items keep theirs`() = runTest {
        val jars = item("Glas")
        val lids = item("Deckel", StockKind.LIDS)
        val purchase = book(jars, 10_000)
        book(lids, 5_000)
        later()

        assertTrue(stock.deleteItem(jars.meta.id) is WriteResult.Saved)

        assertNull(stock.observeBooking(purchase.meta.id).first())
        assertEquals(listOf(lids.meta.id), stock.observeSummaries().first().map { it.item.meta.id })
        assertEquals(5_000, stock.observeItem(lids.meta.id).first()?.levelMilli)
        val tombstones = db.syncDao().allStockBookings().filter { it.meta.deletedAt != null }
        assertEquals(listOf(db.syncDao().allStockItems().first { it.name == "Glas" }.meta.deletedAt), tombstones.map { it.meta.deletedAt })
        assertEquals(WriteResult.NotFound, stock.deleteItem(jars.meta.id))
    }
}
