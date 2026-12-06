package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomKoerungRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.repository.KoerungRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeKoerungRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [KoerungRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class KoerungContract {
    protected abstract fun repository(): KoerungRepository

    /** A queen the results can belong to. */
    protected abstract suspend fun newQueen(): UUID

    private val results by lazy { repository() }

    private fun input(
        queen: UUID,
        date: LocalDate = TODAY,
        counts: Map<KoerungCount, Int> = mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15),
    ) = KoerungResultInput(queen, date, KoerungKind.FULL, 50, 25, 235, 410, -35, counts)

    private suspend fun create(input: KoerungResultInput): KoerungResult = (results.create(input) as WriteResult.Saved).value

    @Test
    fun `KO-01 KO-02 a result is saved with every field and its counts, newest first`() = runTest {
        val queen = newQueen()
        val older = create(input(queen, TODAY.minusDays(30)))
        val newer = create(input(queen))

        assertEquals(listOf(newer, older), results.observeAll().first())
        assertEquals(newer, results.observe(newer.meta.id).first())
        assertEquals(mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15), newer.counts)
        assertEquals(-35, newer.discoidalShiftHundredths)
    }

    @Test
    fun `KO-02 counts of zero are not kept`() = runTest {
        val saved = create(input(newQueen(), counts = mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 0)))

        assertEquals(mapOf(KoerungCount.HAIR_SHORT to 35), saved.counts)
    }

    @Test
    fun `KO-01 a date in the future is rejected and nothing is saved`() = runTest {
        val queen = newQueen()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), results.create(input(queen, TODAY.plusDays(1))))
        assertEquals(emptyList<KoerungResult>(), results.observeAll().first())
    }

    @Test
    fun `KO-02 counts above the sample or below zero are rejected`() = runTest {
        val queen = newQueen()

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.KOERUNG_COUNTS_EXCEED_SAMPLE)),
            results.create(input(queen, counts = mapOf(KoerungCount.HAIR_SHORT to 51))),
        )
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.KOERUNG_COUNT_NEGATIVE)),
            results.create(input(queen, counts = mapOf(KoerungCount.HAIR_SHORT to -1))),
        )
    }

    @Test
    fun `KO-01 an update changes the result but not its queen`() = runTest {
        val queen = newQueen()
        val other = newQueen()
        val saved = create(input(queen))

        val changed = (results.update(saved.meta.id, input(other, counts = mapOf(KoerungCount.HAIR_SHORT to 50))) as WriteResult.Saved).value

        assertEquals(queen, changed.queenId)
        assertEquals(mapOf(KoerungCount.HAIR_SHORT to 50), changed.counts)
        assertEquals(changed, results.observe(saved.meta.id).first())
    }

    @Test
    fun `KO-01 an invalid update is rejected and the result stays as it was`() = runTest {
        val queen = newQueen()
        val saved = create(input(queen))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), results.update(saved.meta.id, input(queen, TODAY.plusDays(1))))
        assertEquals(saved, results.observe(saved.meta.id).first())
    }

    @Test
    fun `KO-01 a deleted result is gone and cannot be changed`() = runTest {
        val queen = newQueen()
        val saved = create(input(queen))

        assertEquals(WriteResult.Saved(Unit), results.delete(saved.meta.id))

        assertNull(results.observe(saved.meta.id).first())
        assertEquals(emptyList<KoerungResult>(), results.observeAll().first())
        assertEquals(WriteResult.NotFound, results.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, results.update(saved.meta.id, input(queen)))
    }
}

class FakeKoerungContractTest : KoerungContract() {
    override fun repository(): KoerungRepository = FakeKoerungRepository()

    // The fake does not check that the queen exists; that rule stays in the Room test.
    override suspend fun newQueen(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomKoerungContractTest : KoerungContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): KoerungRepository = RoomKoerungRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newQueen(): UUID =
        (RoomQueenRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(QueenInput(year = 2025)) as WriteResult.Saved).value.meta.id
}
