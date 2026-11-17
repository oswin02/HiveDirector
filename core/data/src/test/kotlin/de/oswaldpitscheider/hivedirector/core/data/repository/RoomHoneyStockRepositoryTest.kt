package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HoneyCorrectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

// SA-08, SA-10: the honey stock in the database and its corrections.
@RunWith(AndroidJUnit4::class)
class RoomHoneyStockRepositoryTest : DatabaseTest() {

    private val stock by lazy { RoomHoneyStockRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val fillings by lazy { RoomHarvestFillingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val products by lazy { RoomProductRepository(db, clock, ids, devices) }
    private val sales by lazy { RoomSaleRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private val day = LocalDate.of(2026, 6, 10)

    private suspend fun batch(code: String = "L26A01"): HarvestBatch {
        val batch = (harvest.createBatch(HarvestBatchInput(code, day)) as WriteResult.Saved).value
        harvest.createEntry(HarvestEntryInput(batch.meta.id, null, "40"))
        fillings.create(HarvestFillingInput(batch.meta.id, day, jars = "20", jarGrams = "500"))
        return batch
    }

    private suspend fun product(): Product = (products.create(ProductInput("Honig 500 g", null, 500, 800)) as WriteResult.Saved).value

    @Test
    fun `SA-08 the stock is calculated from the harvest, fillings, sales and corrections`() = runTest {
        val batch = batch()
        val product = product()
        sales.create(SaleInput(day), listOf(SaleLineInput(product.meta.id, batch.meta.id, jars = 5, unitPriceCents = 800)))
        stock.create(HoneyCorrectionInput(batch.meta.id, day, jarGrams = 500, jars = 2, reason = HoneyCorrectionReason.BREAKAGE))
        stock.create(HoneyCorrectionInput(batch.meta.id, day, grams = 1_000, reason = HoneyCorrectionReason.OWN_USE))

        val result = stock.observeBatch(batch.meta.id).first()!!

        assertEquals(40_000L - 10_000L - 1_000L, result.looseGrams)
        assertEquals(mapOf(500 to 13), result.jars)
    }

    @Test
    fun `SA-08 the lines of one sale can be left out`() = runTest {
        val batch = batch()
        val product = product()
        val sale = (sales.create(SaleInput(day), listOf(SaleLineInput(product.meta.id, batch.meta.id, jars = 5, unitPriceCents = 800))) as WriteResult.Saved).value

        assertEquals(mapOf(500 to 15), stock.observeAll().first().single().jars)
        assertEquals(mapOf(500 to 20), stock.observeAll(exceptSale = sale.sale.meta.id).first().single().jars)
    }

    @Test
    fun `SA-08 a deleted batch has no stock, deleted sales and corrections are not counted`() = runTest {
        val kept = batch("A")
        val gone = batch("B")
        harvest.deleteBatch(gone.meta.id)
        val correction = (stock.create(HoneyCorrectionInput(kept.meta.id, day, grams = 1_000, reason = HoneyCorrectionReason.LOSS)) as WriteResult.Saved).value
        stock.delete(correction.meta.id)

        val all = stock.observeAll().first()

        assertEquals(listOf("A"), all.map { it.batch.code })
        assertEquals(30_000L, all.single().looseGrams)
    }

    @Test
    fun `SA-10 a correction is saved, changed and deleted, the batch must exist`() = runTest {
        val batch = batch()

        val saved = (stock.create(HoneyCorrectionInput(batch.meta.id, day, jarGrams = 500, jars = 1, reason = HoneyCorrectionReason.GIFT, notes = "Nachbar")) as WriteResult.Saved).value
        assertEquals(listOf(1, "Nachbar"), listOf(saved.meta.version, saved.notes))
        assertEquals(listOf(saved), stock.observeCorrections(batch.meta.id).first())

        later()
        val changed = (stock.update(saved.meta.id, HoneyCorrectionInput(batch.meta.id, day, jarGrams = 500, jars = 3, reason = HoneyCorrectionReason.GIFT)) as WriteResult.Saved).value
        assertEquals(listOf(2, 3, null), listOf<Any?>(changed.meta.version, changed.jars, changed.notes))
        assertEquals(changed, stock.observeCorrection(saved.meta.id).first())

        assertEquals(WriteResult.Saved(Unit), stock.delete(saved.meta.id))
        assertNull(stock.observeCorrection(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, stock.delete(saved.meta.id))

        val rejected = stock.create(HoneyCorrectionInput(java.util.UUID.randomUUID(), day, grams = 100, reason = HoneyCorrectionReason.LOSS))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)), rejected)
    }

    @Test
    fun `SA-10 a correction cannot change the batch it belongs to`() = runTest {
        val a = batch("A")
        val b = batch("B")
        val saved = (stock.create(HoneyCorrectionInput(a.meta.id, day, grams = 100, reason = HoneyCorrectionReason.LOSS)) as WriteResult.Saved).value

        val changed = (stock.update(saved.meta.id, HoneyCorrectionInput(b.meta.id, day, grams = 100, reason = HoneyCorrectionReason.LOSS)) as WriteResult.Saved).value

        assertEquals(a.meta.id, changed.batchId)
    }
}
