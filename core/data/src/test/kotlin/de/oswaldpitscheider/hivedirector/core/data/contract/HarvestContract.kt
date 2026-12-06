package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [HarvestRepository] must pass, the fake as well as Room (ADR 0120): batches and entries. The day is [TODAY]. */
abstract class HarvestContract {
    protected abstract fun repository(): HarvestRepository

    /** A colony an entry can name. */
    protected abstract suspend fun newColony(): UUID

    private val harvest by lazy { repository() }

    private val taken = WriteResult.Rejected(setOf(ValidationError.BATCH_CODE_TAKEN))

    private suspend fun batch(code: String, date: LocalDate = TODAY): HarvestBatch =
        (harvest.createBatch(HarvestBatchInput(code, date)) as WriteResult.Saved).value

    private suspend fun entry(batch: HarvestBatch, kg: String, colony: UUID? = null): HarvestEntry =
        (harvest.createEntry(HarvestEntryInput(batch.meta.id, colony, kg)) as WriteResult.Saved).value

    private suspend fun codes() = harvest.observeBatches().first().map { it.code }

    @Test
    fun `HV-01 batches are saved and listed newest extraction first`() = runTest {
        batch("2026-06-A", TODAY.minusDays(30))
        val newest = batch("2026-07-A")

        assertEquals(listOf("2026-07-A", "2026-06-A"), codes())
        assertEquals(newest, harvest.observeBatch(newest.meta.id).first())
    }

    @Test
    fun `HV-01 a batch without a code is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.BATCH_CODE_MISSING)), harvest.createBatch(HarvestBatchInput(" ", TODAY)))
        assertEquals(emptyList<String>(), codes())
    }

    @Test
    fun `HV-02 a code used by another live batch is rejected, ignoring case`() = runTest {
        val first = batch("2026-07-A")
        val second = batch("2026-07-B")

        assertEquals(taken, harvest.createBatch(HarvestBatchInput("2026-07-a", TODAY)))
        assertEquals(taken, harvest.updateBatch(second.meta.id, HarvestBatchInput("2026-07-a", TODAY)))
        assertTrue(harvest.updateBatch(first.meta.id, HarvestBatchInput("2026-07-a", TODAY)) is WriteResult.Saved)

        harvest.deleteBatch(first.meta.id)

        assertTrue(harvest.createBatch(HarvestBatchInput("2026-07-A", TODAY)) is WriteResult.Saved)
    }

    @Test
    fun `HV-11 a batch extracted in the future is rejected`() = runTest {
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            harvest.createBatch(HarvestBatchInput(code = "2026-A", date = TODAY.plusDays(1))),
        )
    }

    @Test
    fun `HV-01 an update changes the batch and keeps its id`() = runTest {
        val saved = batch("2026-07-A")

        val renamed = (harvest.updateBatch(saved.meta.id, HarvestBatchInput("2026-07-Z", TODAY, honeyType = "Blüte")) as WriteResult.Saved).value

        assertEquals(saved.meta.id, renamed.meta.id)
        assertEquals("Blüte", renamed.honeyType)
        assertEquals(renamed, harvest.observeBatch(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, harvest.updateBatch(UUID(9, 9), HarvestBatchInput("X", TODAY)))
    }

    @Test
    fun `HV-03 entries are added with and without a colony`() = runTest {
        val colony = newColony()
        val batch = batch("2026-07-A")

        val withColony = entry(batch, "12,5", colony)
        val without = entry(batch, "0.8")

        assertEquals(Grams(12_500), withColony.amount)
        assertEquals(Grams(800), without.amount)
        assertEquals(setOf(withColony, without), harvest.observeEntries(batch.meta.id).first().toSet())
        assertEquals(listOf(withColony), harvest.observeEntriesOfColony(colony).first())
    }

    @Test
    fun `HV-04 an amount that is not positive is rejected`() = runTest {
        val batch = batch("2026-07-A")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.AMOUNT_NOT_POSITIVE)), harvest.createEntry(HarvestEntryInput(batch.meta.id, amountKg = "0")))
        assertEquals(emptyList<HarvestEntry>(), harvest.observeEntries(batch.meta.id).first())
    }

    @Test
    fun `HV-06 the live entries of all batches are read at once`() = runTest {
        val first = batch("2026-06-A")
        val second = batch("2026-06-B")
        val gone = batch("2026-06-C")
        val a = entry(first, "10")
        val b = entry(second, "2,5")
        entry(gone, "7")
        harvest.deleteBatch(gone.meta.id)

        assertEquals(setOf(a, b), harvest.observeAllEntries().first().toSet())
    }

    @Test
    fun `HV-08 deleting a batch also deletes its entries, the other batches keep theirs`() = runTest {
        val batch = batch("2026-07-A")
        val other = batch("2026-07-B")
        entry(batch, "5")
        val kept = entry(other, "3")

        assertEquals(WriteResult.Saved(Unit), harvest.deleteBatch(batch.meta.id))

        assertNull(harvest.observeBatch(batch.meta.id).first())
        assertEquals(emptyList<HarvestEntry>(), harvest.observeEntries(batch.meta.id).first())
        assertEquals(listOf(kept), harvest.observeEntries(other.meta.id).first())
        assertEquals(WriteResult.NotFound, harvest.deleteBatch(batch.meta.id))
    }

    @Test
    fun `HV-03 an entry is changed and deleted`() = runTest {
        val batch = batch("2026-07-A")
        val saved = entry(batch, "1")

        val updated = (harvest.updateEntry(saved.meta.id, HarvestEntryInput(batch.meta.id, amountKg = "2")) as WriteResult.Saved).value

        assertEquals(Grams(2_000), updated.amount)
        assertEquals(listOf(updated), harvest.observeEntries(batch.meta.id).first())
        assertEquals(WriteResult.Saved(Unit), harvest.deleteEntry(saved.meta.id))
        assertEquals(emptyList<HarvestEntry>(), harvest.observeEntries(batch.meta.id).first())
        assertEquals(WriteResult.NotFound, harvest.updateEntry(saved.meta.id, HarvestEntryInput(batch.meta.id, amountKg = "2")))
        assertEquals(WriteResult.NotFound, harvest.deleteEntry(saved.meta.id))
    }
}

class FakeHarvestContractTest : HarvestContract() {
    override fun repository(): HarvestRepository = FakeHarvestRepository()

    // The fake does not check that the colony, the batch of an entry or a container exist; those rules stay in the Room test.
    override suspend fun newColony(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomHarvestContractTest : HarvestContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): HarvestRepository = RoomHarvestRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newColony(): UUID =
        (RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ColonyInput("Linde")) as WriteResult.Saved).value.meta.id
}
