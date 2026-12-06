package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HoneyCorrectionInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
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

/**
 * The cases every [HoneyStockRepository] must pass, the fake as well as Room (ADR 0120): the corrections (SA-10). The stock
 * itself is calculated from the harvest (SA-08); the fake takes it from the test, so it stays in the Room test.
 */
abstract class HoneyStockContract {
    protected abstract fun repository(): HoneyStockRepository

    /** A batch the corrections can belong to. */
    protected abstract suspend fun newBatch(code: String): UUID

    private val stock by lazy { repository() }

    private suspend fun correction(batch: UUID, grams: Int = 100, reason: HoneyCorrectionReason = HoneyCorrectionReason.LOSS): HoneyCorrection =
        (stock.create(HoneyCorrectionInput(batch, TODAY, grams = grams, reason = reason)) as WriteResult.Saved).value

    @Test
    fun `SA-10 a correction is saved, changed and deleted`() = runTest {
        val batch = newBatch("L26A01")

        val saved = (stock.create(HoneyCorrectionInput(batch, TODAY, jarGrams = 500, jars = 1, reason = HoneyCorrectionReason.GIFT, notes = "Nachbar")) as WriteResult.Saved).value
        assertEquals("Nachbar", saved.notes)
        assertEquals(listOf(saved), stock.observeCorrections(batch).first())

        val changed = (stock.update(saved.meta.id, HoneyCorrectionInput(batch, TODAY, jarGrams = 500, jars = 3, reason = HoneyCorrectionReason.GIFT)) as WriteResult.Saved).value
        assertEquals(listOf(3, null), listOf(changed.jars, changed.notes))
        assertEquals(changed, stock.observeCorrection(saved.meta.id).first())

        assertEquals(WriteResult.Saved(Unit), stock.delete(saved.meta.id))
        assertNull(stock.observeCorrection(saved.meta.id).first())
        assertEquals(emptyList<HoneyCorrection>(), stock.observeCorrections(batch).first())
        assertEquals(WriteResult.NotFound, stock.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, stock.update(saved.meta.id, HoneyCorrectionInput(batch, TODAY, grams = 1, reason = HoneyCorrectionReason.LOSS)))
    }

    @Test
    fun `SA-10 an invalid correction is rejected and nothing is saved`() = runTest {
        val batch = newBatch("L26A01")

        val result = stock.create(HoneyCorrectionInput(batch, TODAY.plusDays(1), grams = 100, reason = HoneyCorrectionReason.LOSS))

        assertTrue(result is WriteResult.Rejected)
        assertEquals(emptyList<HoneyCorrection>(), stock.observeCorrections(batch).first())
    }

    @Test
    fun `SA-10 the corrections of a batch are listed newest first and only for that batch`() = runTest {
        val a = newBatch("A")
        val b = newBatch("B")
        stock.create(HoneyCorrectionInput(a, TODAY.minusDays(5), grams = 100, reason = HoneyCorrectionReason.LOSS))
        stock.create(HoneyCorrectionInput(a, TODAY.minusDays(1), grams = 200, reason = HoneyCorrectionReason.LOSS))
        correction(b)

        assertEquals(listOf(TODAY.minusDays(1), TODAY.minusDays(5)), stock.observeCorrections(a).first().map { it.date })
    }

    @Test
    fun `SA-10 a correction cannot change the batch it belongs to`() = runTest {
        val a = newBatch("A")
        val b = newBatch("B")
        val saved = correction(a)

        val changed = (stock.update(saved.meta.id, HoneyCorrectionInput(b, TODAY, grams = 100, reason = HoneyCorrectionReason.LOSS)) as WriteResult.Saved).value

        assertEquals(a, changed.batchId)
    }
}

class FakeHoneyStockContractTest : HoneyStockContract() {
    override fun repository(): HoneyStockRepository = FakeHoneyStockRepository()

    // The fake does not check that the batch exists; that rule stays in the Room test.
    override suspend fun newBatch(code: String): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomHoneyStockContractTest : HoneyStockContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): HoneyStockRepository = RoomHoneyStockRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newBatch(code: String): UUID =
        (RoomHarvestRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.createBatch(HarvestBatchInput(code, TODAY)) as WriteResult.Saved).value.meta.id
}
