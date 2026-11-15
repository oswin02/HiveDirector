package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestLiquefactionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHarvestFillingRepositoryTest : DatabaseTest() {

    private val fillings by lazy { RoomHarvestFillingRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val liquefactions by lazy { RoomHarvestLiquefactionRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val day = LocalDate.of(2026, 6, 15)

    private suspend fun batch(code: String = "L26A01"): HarvestBatch = (harvest.createBatch(HarvestBatchInput(code, day)) as WriteResult.Saved).value

    private fun filling(batch: HarvestBatch, jars: String = "40", from: String = "1001", to: String = "1040") =
        HarvestFillingInput(batch.meta.id, day, jars, from, to, "500")

    private fun liquefaction(batch: HarvestBatch, honey: String = "38") = HarvestLiquefactionInput(batch.meta.id, day, honey, "Gerät A", "45")

    @Test
    fun `HQ-07 a filling is saved with version 1, listed newest first and edited`() = runTest {
        val b = batch()
        val first = (fillings.create(filling(b)) as WriteResult.Saved).value
        later()
        val second = (fillings.create(filling(b, from = "1041", to = "1080")) as WriteResult.Saved).value

        assertEquals(listOf(1, 40, 1001, 1040, 500), listOf(first.meta.version, first.jars, first.labelFrom, first.labelTo, first.jarGrams))
        assertEquals(listOf(second.meta.id, first.meta.id), fillings.observeOfBatch(b.meta.id).first().map { it.meta.id })
        assertEquals(2, fillings.observeAll().first().size)

        later()
        val changed = (fillings.update(first.meta.id, filling(b, jars = "39")) as WriteResult.Saved).value
        assertEquals(listOf(2, 39), listOf(changed.meta.version, changed.jars))
    }

    @Test
    fun `HQ-07 a filling of a missing batch or with wrong values is rejected`() = runTest {
        val b = batch()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)), fillings.create(HarvestFillingInput(UUID.randomUUID(), day, "5")))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.JARS_INVALID)), fillings.create(filling(b, jars = "0")))
        assertEquals(WriteResult.NotFound, fillings.update(UUID.randomUUID(), filling(b)))
    }

    @Test
    fun `HQ-07 a filling is deleted`() = runTest {
        val b = batch()
        val saved = (fillings.create(filling(b)) as WriteResult.Saved).value

        assertTrue(fillings.delete(saved.meta.id) is WriteResult.Saved)

        assertTrue(fillings.observeOfBatch(b.meta.id).first().isEmpty())
        assertEquals(WriteResult.NotFound, fillings.delete(saved.meta.id))
    }

    @Test
    fun `HQ-09 a re-liquefying is saved, edited and deleted`() = runTest {
        val b = batch()
        val saved = (liquefactions.create(liquefaction(b)) as WriteResult.Saved).value
        assertEquals(listOf(1, 38, "Gerät A", 45), listOf(saved.meta.version, saved.honeyCelsius, saved.device, saved.deviceCelsius))
        later()

        val changed = (liquefactions.update(saved.meta.id, liquefaction(b, honey = "41")) as WriteResult.Saved).value
        assertEquals(41, changed.honeyCelsius)
        assertEquals(changed, liquefactions.observeOfBatch(b.meta.id).first().single())
        assertEquals(1, liquefactions.observeAll().first().size)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TEMPERATURE_OUT_OF_RANGE)), liquefactions.create(liquefaction(b, honey = "5")))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)), liquefactions.create(HarvestLiquefactionInput(UUID.randomUUID(), day, "38")))

        assertTrue(liquefactions.delete(saved.meta.id) is WriteResult.Saved)
        assertTrue(liquefactions.observeOfBatch(b.meta.id).first().isEmpty())
    }

    @Test
    fun `HQ-12 deleting a batch deletes its fillings and re-liquefyings with the same time`() = runTest {
        val b = batch()
        fillings.create(filling(b))
        liquefactions.create(liquefaction(b))
        later()

        assertTrue(harvest.deleteBatch(b.meta.id) is WriteResult.Saved)

        assertTrue(fillings.observeAll().first().isEmpty())
        assertTrue(liquefactions.observeAll().first().isEmpty())
        assertEquals(now.toEpochMilli(), db.harvestFillingDao().all().single().meta.deletedAt?.toEpochMilli())
        assertEquals(now.toEpochMilli(), db.harvestLiquefactionDao().all().single().meta.deletedAt?.toEpochMilli())
    }
}
