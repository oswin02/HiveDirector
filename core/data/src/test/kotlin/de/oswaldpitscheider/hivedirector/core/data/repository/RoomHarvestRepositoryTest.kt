package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHarvestRepositoryTest : DatabaseTest() {

    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val containerRepo by lazy { RoomHarvestContainerRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val june1 = LocalDate.of(2026, 6, 1)

    private suspend fun colony(): Colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value

    private suspend fun batch(code: String, date: LocalDate = june1): HarvestBatch =
        (harvest.createBatch(HarvestBatchInput(code, date)) as WriteResult.Saved).value

    private suspend fun entry(batch: HarvestBatch, kg: String, colony: Colony? = null): HarvestEntry =
        (harvest.createEntry(HarvestEntryInput(batch.meta.id, colony?.meta?.id, kg)) as WriteResult.Saved).value

    private suspend fun total(batch: HarvestBatch): Grams = HarvestTotals.batchTotal(batch, harvest.observeEntries(batch.meta.id).first())

    @Test
    fun `HV-01 batches are saved and listed newest extraction first`() = runTest {
        batch("2026-06-A", june1.minusDays(30))
        val newest = batch("2026-07-A")

        assertEquals(1, newest.meta.version)
        assertEquals(listOf("2026-07-A", "2026-06-A"), harvest.observeBatches().first().map { it.code })
        assertEquals(newest, harvest.observeBatch(newest.meta.id).first())
    }

    @Test
    fun `HV-02 a code used by another live batch is rejected, ignoring case`() = runTest {
        val taken = WriteResult.Rejected(setOf(ValidationError.BATCH_CODE_TAKEN))
        val first = batch("2026-07-A")
        val second = batch("2026-07-B")

        assertEquals(taken, harvest.createBatch(HarvestBatchInput("2026-07-a", june1)))
        assertEquals(taken, harvest.updateBatch(second.meta.id, HarvestBatchInput("2026-07-a", june1)))
        assertTrue(harvest.updateBatch(first.meta.id, HarvestBatchInput("2026-07-a", june1)) is WriteResult.Saved)

        harvest.deleteBatch(first.meta.id)

        assertTrue(harvest.createBatch(HarvestBatchInput("2026-07-A", june1)) is WriteResult.Saved)
    }

    @Test
    fun `HV-11 a batch extracted in the future is rejected`() = runTest {
        val tomorrow = now.atZone(ZoneOffset.UTC).toLocalDate().plusDays(1)

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            harvest.createBatch(HarvestBatchInput(code = "2026-A", date = tomorrow)),
        )
    }

    @Test
    fun `HV-06 the live entries of all live batches are read at once for the batch totals`() = runTest {
        val first = batch("2026-06-A")
        val second = batch("2026-06-B")
        val gone = batch("2026-06-C")
        val a = entry(first, "10")
        val b = entry(second, "2,5")
        entry(gone, "7")
        harvest.deleteBatch(gone.meta.id)

        assertEquals(setOf(a.meta.id, b.meta.id), harvest.observeAllEntries().first().map { it.meta.id }.toSet())
    }

    @Test
    fun `HV-03 entries are added with and without a colony and count towards the total`() = runTest {
        val colony = colony()
        val batch = batch("2026-07-A")

        val withColony = entry(batch, "12,5", colony)
        entry(batch, "0.8")

        assertEquals(Grams(12_500), withColony.amount)
        assertEquals(Grams(13_300), total(batch))
        assertEquals(listOf(withColony), harvest.observeEntriesOfColony(colony.meta.id).first())
    }

    @Test
    fun `an entry needs a live batch and, if given, a live colony`() = runTest {
        val batch = batch("2026-07-A")
        val gone = colony()
        colonies.delete(gone.meta.id)

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)),
            harvest.createEntry(HarvestEntryInput(UUID.randomUUID(), amountKg = "1")),
        )
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)),
            harvest.createEntry(HarvestEntryInput(batch.meta.id, gone.meta.id, "1")),
        )
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.AMOUNT_NOT_POSITIVE)),
            harvest.createEntry(HarvestEntryInput(batch.meta.id, amountKg = "0")),
        )
    }

    @Test
    fun `HV-08 deleting a batch also deletes its entries with the same deletedAt`() = runTest {
        val batch = batch("2026-07-A")
        val other = batch("2026-07-B")
        val entry = entry(batch, "5")
        val kept = entry(other, "3")
        later()

        assertEquals(WriteResult.Saved(Unit), harvest.deleteBatch(batch.meta.id))

        assertNull(harvest.observeBatch(batch.meta.id).first())
        assertEquals(emptyList<HarvestEntry>(), harvest.observeEntries(batch.meta.id).first())
        assertEquals(now.toEpochMilli().toString(), column("harvest_batch", batch.meta.id, "deletedAt"))
        assertEquals(now.toEpochMilli().toString(), column("harvest_entry", entry.meta.id, "deletedAt"))
        assertEquals("2", column("harvest_entry", entry.meta.id, "version"))
        assertEquals(listOf(kept), harvest.observeEntries(other.meta.id).first())
    }

    @Test
    fun `HV-09 entries of a deleted colony stay in the batch, keep the colony and count towards the total`() = runTest {
        val colony = colony()
        val batch = batch("2026-07-A")
        val entry = entry(batch, "12,5", colony)
        entry(batch, "1")

        colonies.delete(colony.meta.id)

        assertEquals(listOf(entry), harvest.observeEntries(batch.meta.id).first().filter { it.colonyId != null })
        assertEquals(Grams(13_500), total(batch))
        assertEquals(listOf(entry), harvest.observeEntriesOfColony(colony.meta.id).first())
    }

    @Test
    fun `HV-09 an entry of a deleted colony can still be corrected`() = runTest {
        val colony = colony()
        val batch = batch("2026-07-A")
        val entry = entry(batch, "12,5", colony)
        colonies.delete(colony.meta.id)

        val corrected = harvest.updateEntry(entry.meta.id, HarvestEntryInput(batch.meta.id, colony.meta.id, "12"))

        assertEquals(Grams(12_000), (corrected as WriteResult.Saved).value.amount)
    }

    @Test
    fun `updates increase the version, deletes hide the record`() = runTest {
        val batch = batch("2026-07-A")
        val entry = entry(batch, "1")
        setSyncedVersion("harvest_entry", entry.meta.id, 1)
        later()

        val updated = (harvest.updateEntry(entry.meta.id, HarvestEntryInput(batch.meta.id, amountKg = "2")) as WriteResult.Saved).value
        val renamed = (harvest.updateBatch(batch.meta.id, HarvestBatchInput("2026-07-Z", june1, honeyType = "Blüte")) as WriteResult.Saved).value

        assertEquals(2, updated.meta.version)
        assertEquals("1", column("harvest_entry", entry.meta.id, "syncedVersion"))
        assertEquals(2, renamed.meta.version)
        assertEquals(WriteResult.Saved(Unit), harvest.deleteEntry(entry.meta.id))
        assertEquals(emptyList<HarvestEntry>(), harvest.observeEntries(batch.meta.id).first())
        assertEquals(WriteResult.NotFound, harvest.updateEntry(entry.meta.id, HarvestEntryInput(batch.meta.id, amountKg = "2")))
        assertEquals(WriteResult.NotFound, harvest.deleteEntry(entry.meta.id))
    }

    @Test
    fun `HV-26 a batch can name a free container, not a container another batch holds`() = runTest {
        val bucket = (containerRepo.create(HarvestContainerInput("Eimer 1")) as WriteResult.Saved).value
        val first = (harvest.createBatch(HarvestBatchInput("2026-07-A", june1, containerId = bucket.meta.id)) as WriteResult.Saved).value

        val second = harvest.createBatch(HarvestBatchInput("2026-07-B", june1, containerId = bucket.meta.id))
        val unknown = harvest.createBatch(HarvestBatchInput("2026-07-C", june1, containerId = UUID.randomUUID()))

        assertEquals(bucket.meta.id, first.containerId)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.CONTAINER_NOT_FREE)), second)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.CONTAINER_NOT_FREE)), unknown)
    }

    @Test
    fun `HV-27 an emptied container is free again and its batch keeps it, also after the container is deleted`() = runTest {
        val bucket = (containerRepo.create(HarvestContainerInput("Eimer 1")) as WriteResult.Saved).value
        val first = (harvest.createBatch(HarvestBatchInput("2026-07-A", june1, containerId = bucket.meta.id)) as WriteResult.Saved).value
        later()

        val emptied = (harvest.updateBatch(first.meta.id, HarvestBatchInput("2026-07-A", june1, containerId = bucket.meta.id, emptiedOn = june1.plusDays(5))) as WriteResult.Saved).value
        val next = harvest.createBatch(HarvestBatchInput("2026-08-A", june1, containerId = bucket.meta.id))
        containerRepo.delete(bucket.meta.id)

        assertEquals(listOf(bucket.meta.id, june1.plusDays(5)), listOf(emptied.containerId, emptied.emptiedOn))
        assertTrue(next is WriteResult.Saved)
        assertEquals(bucket.meta.id, harvest.observeBatch(first.meta.id).first()!!.containerId)
    }

    @Test
    fun `HV-27 the batch in a container can be changed without the container counting as taken, and emptying obeys the dates`() = runTest {
        val bucket = (containerRepo.create(HarvestContainerInput("Eimer 1")) as WriteResult.Saved).value
        val batch = (harvest.createBatch(HarvestBatchInput("2026-07-A", june1, containerId = bucket.meta.id)) as WriteResult.Saved).value

        assertTrue(harvest.updateBatch(batch.meta.id, HarvestBatchInput("2026-07-A", june1, honeyType = "Linden", containerId = bucket.meta.id)) is WriteResult.Saved)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.END_BEFORE_START)), harvest.updateBatch(batch.meta.id, HarvestBatchInput("2026-07-A", june1, containerId = bucket.meta.id, emptiedOn = june1.minusDays(1))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), harvest.updateBatch(batch.meta.id, HarvestBatchInput("2026-07-A", june1, containerId = bucket.meta.id, emptiedOn = LocalDate.of(2999, 1, 1))))
    }
}
