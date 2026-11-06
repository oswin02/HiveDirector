package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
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
class RoomHarvestExtractionRepositoryTest : DatabaseTest() {

    private val extractions by lazy { RoomHarvestExtractionRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val removals by lazy { RoomHarvestRemovalRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val day = LocalDate.of(2026, 6, 15)

    private suspend fun colony(name: String = "Linde"): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value

    private suspend fun batch(code: String = "2026-06-A"): HarvestBatch = (harvest.createBatch(HarvestBatchInput(code, day)) as WriteResult.Saved).value

    private suspend fun removal(colony: Colony, combs: String = "5"): HarvestRemoval =
        (removals.create(HarvestRemovalInput(colony.meta.id, day, combs), Grams(2_000)) as WriteResult.Saved).value

    private fun input(batch: HarvestBatch, kg: String = "20", date: LocalDate = day) = HarvestExtractionInput(batch.meta.id, date, null, kg)

    private suspend fun openIds() = HarvestRemovals.open(removals.observeAll().first(), extractions.observeAll().first()).map { it.meta.id }.toSet()

    @Test
    fun `HV-22 an extraction is saved with version 1, and the removals chosen belong to it`() = runTest {
        val b = batch()
        val first = removal(colony())
        val second = removal(colony("Akazie"))
        val third = removal(colony("Birke"))

        val saved = (extractions.record(input(b, "38,5"), setOf(first.meta.id, second.meta.id)) as WriteResult.Saved).value

        assertEquals(listOf(1, Grams(38_500), b.meta.id), listOf(saved.meta.version, saved.amount, saved.batchId))
        assertEquals(setOf(third.meta.id), openIds())
        assertEquals(setOf(first.meta.id, second.meta.id), removals.observeAll().first().filter { it.extractionId == saved.meta.id }.map { it.meta.id }.toSet())
    }

    @Test
    fun `HV-22 an extraction needs no removal`() = runTest {
        val b = batch()

        assertTrue(extractions.record(input(b), emptySet()) is WriteResult.Saved)
        assertEquals(1, extractions.observeOfBatch(b.meta.id).first().size)
    }

    @Test
    fun `HV-22 a removal in another extraction, an unknown one, an invalid value or a missing batch save nothing`() = runTest {
        val b = batch()
        val taken = removal(colony())
        extractions.record(input(b), setOf(taken.meta.id))
        val free = removal(colony("Akazie"))

        val twice = extractions.record(input(b), setOf(free.meta.id, taken.meta.id))
        val unknown = extractions.record(input(b), setOf(UUID.randomUUID()))
        val invalid = extractions.record(input(b, kg = "0"), setOf(free.meta.id))
        val missing = extractions.record(HarvestExtractionInput(UUID.randomUUID(), day, null, "5"), emptySet())

        assertEquals(WriteResult.Rejected(setOf(ValidationError.REMOVAL_NOT_AVAILABLE)), twice)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.REMOVAL_NOT_AVAILABLE)), unknown)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.AMOUNT_NOT_POSITIVE)), invalid)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)), missing)
        assertEquals(1, extractions.observeAll().first().size)
        assertEquals(setOf(free.meta.id), openIds())
    }

    @Test
    fun `HV-22 changing an extraction takes removals in and out, and corrects the amount`() = runTest {
        val b = batch()
        val first = removal(colony())
        val second = removal(colony("Akazie"))
        val saved = (extractions.record(input(b, "20"), setOf(first.meta.id)) as WriteResult.Saved).value
        later()

        val changed = (extractions.update(saved.meta.id, input(b, "31,25"), setOf(second.meta.id)) as WriteResult.Saved).value

        assertEquals(listOf(2, Grams(31_250)), listOf(changed.meta.version, changed.amount))
        assertEquals(setOf(first.meta.id), openIds())
        assertEquals(WriteResult.NotFound, extractions.update(UUID.randomUUID(), input(b), emptySet()))
    }

    @Test
    fun `HV-22 HV-24 deleting an extraction frees its removals`() = runTest {
        val b = batch()
        val first = removal(colony())
        val saved = (extractions.record(input(b), setOf(first.meta.id)) as WriteResult.Saved).value

        assertEquals(WriteResult.Saved(Unit), extractions.delete(saved.meta.id))

        assertEquals(emptyList<HarvestExtraction>(), extractions.observeOfBatch(b.meta.id).first())
        assertEquals(setOf(first.meta.id), openIds())
        assertEquals(WriteResult.NotFound, extractions.delete(saved.meta.id))
    }

    @Test
    fun `HV-24 deleting a batch deletes its extractions and entries and frees their removals`() = runTest {
        val b = batch()
        val first = removal(colony())
        extractions.record(input(b), setOf(first.meta.id))
        harvest.createEntry(HarvestEntryInput(b.meta.id, null, "3"))

        harvest.deleteBatch(b.meta.id)

        assertEquals(emptyList<HarvestExtraction>(), extractions.observeAll().first())
        assertEquals(setOf(first.meta.id), openIds())
    }

    @Test
    fun `HV-06 the total of a batch adds its extractions and its entries`() = runTest {
        val b = batch()
        extractions.record(input(b, "20"), emptySet())
        extractions.record(input(b, "10,5"), emptySet())
        harvest.createEntry(HarvestEntryInput(b.meta.id, null, "2"))

        val total = HarvestTotals.batchTotal(b, harvest.observeEntries(b.meta.id).first(), extractions.observeOfBatch(b.meta.id).first())

        assertEquals(Grams(32_500), total)
    }
}
