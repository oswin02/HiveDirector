package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// KO-01, KO-02: Körung results in the database.
@RunWith(AndroidJUnit4::class)
class RoomKoerungRepositoryTest : DatabaseTest() {

    private val results by lazy { RoomKoerungRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val queens by lazy { RoomQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val day = LocalDate.parse("2026-06-10")

    private suspend fun queen(): Queen = (queens.create(QueenInput(year = 2025)) as WriteResult.Saved).value

    private fun input(queen: Queen, date: LocalDate = day, counts: Map<KoerungCount, Int> = mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15)) =
        KoerungResultInput(queen.meta.id, date, KoerungKind.FULL, 1, 50, 25, 235, 410, -35, counts)

    @Test
    fun `KO-01 KO-02 a result is saved with every field and its counts, newest first`() = runTest {
        val q = queen()
        val older = (results.create(input(q, day.minusDays(30))) as WriteResult.Saved).value
        val newer = (results.create(input(q)) as WriteResult.Saved).value

        assertEquals(listOf(newer, older), results.observeAll().first())
        assertEquals(newer, results.observe(newer.meta.id).first())
        assertEquals(1, newer.meta.version)
        assertEquals(mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15), newer.counts)
        assertEquals(-35, newer.discoidalShiftHundredths)
    }

    @Test
    fun `KO-01 an invalid result or one of a missing queen is rejected and nothing is saved`() = runTest {
        val q = queen()

        val future = results.create(input(q, LocalDate.parse("2099-01-01")))
        val missing = results.create(input(q).copy(queenId = UUID.randomUUID()))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), future)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_NOT_FOUND)), missing)
        assertEquals(emptyList<Any>(), results.observeAll().first())
    }

    @Test
    fun `KO-01 an update changes the result but not its queen, and a deleted one is gone`() = runTest {
        val q = queen()
        val other = queen()
        val saved = (results.create(input(q)) as WriteResult.Saved).value
        later()

        val changed = (results.update(saved.meta.id, input(other, counts = mapOf(KoerungCount.HAIR_SHORT to 50))) as WriteResult.Saved).value
        results.delete(saved.meta.id)

        assertEquals(2, changed.meta.version)
        assertEquals(q.meta.id, changed.queenId)
        assertEquals(mapOf(KoerungCount.HAIR_SHORT to 50), changed.counts)
        assertNull(results.observe(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, results.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, results.update(saved.meta.id, input(q)))
    }

    @Test
    fun `KO-01 deleting a queen deletes her results with her`() = runTest {
        val q = queen()
        val kept = queen()
        results.create(input(q))
        val keptResult = (results.create(input(kept)) as WriteResult.Saved).value

        queens.delete(q.meta.id)

        assertEquals(listOf(keptResult), results.observeAll().first())
    }
}
