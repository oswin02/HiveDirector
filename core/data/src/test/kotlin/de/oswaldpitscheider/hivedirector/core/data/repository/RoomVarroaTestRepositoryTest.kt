package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SugarTestInput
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

// BT-09 to BT-11: needle and powdered sugar tests in the database.
@RunWith(AndroidJUnit4::class)
class RoomVarroaTestRepositoryTest : DatabaseTest() {

    private val tests by lazy { RoomVarroaTestRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val day = LocalDate.parse("2026-06-10")

    private suspend fun colony(name: String = "Linde"): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value

    @Test
    fun `BT-09 a needle test is saved with its colony and fields, newest first`() = runTest {
        val linde = colony()
        val older = (tests.create(NeedleTestInput(linde.meta.id, day.minusDays(7), 100, 70)) as WriteResult.Saved).value
        val newer = (tests.create(NeedleTestInput(linde.meta.id, day, 50, 45)) as WriteResult.Saved).value

        assertEquals(listOf(newer, older), tests.observeNeedleTests().first())
        assertEquals(newer, tests.observeNeedleTest(newer.meta.id).first())
        assertEquals(1, newer.meta.version)
        assertEquals(45, newer.cellsCleared)
    }

    @Test
    fun `BT-09 an invalid needle test or one of a missing colony is rejected and nothing is saved`() = runTest {
        val linde = colony()

        val tooMany = tests.create(NeedleTestInput(linde.meta.id, day, 100, 101))
        val missing = tests.create(NeedleTestInput(UUID.randomUUID(), day, 100, 50))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE)), tooMany)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), missing)
        assertEquals(emptyList<Any>(), tests.observeNeedleTests().first())
    }

    @Test
    fun `BT-09 an update changes the test but not its colony, and a deleted one is gone`() = runTest {
        val linde = colony()
        val other = colony("Akazie")
        val saved = (tests.create(NeedleTestInput(linde.meta.id, day, 100, 70)) as WriteResult.Saved).value
        later()

        val changed = (tests.update(saved.meta.id, NeedleTestInput(other.meta.id, day, 100, 80)) as WriteResult.Saved).value
        tests.deleteNeedleTest(saved.meta.id)

        assertEquals(2, changed.meta.version)
        assertEquals(80, changed.cellsCleared)
        assertEquals(linde.meta.id, changed.colonyId)
        assertNull(tests.observeNeedleTest(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, tests.deleteNeedleTest(saved.meta.id))
        assertEquals(WriteResult.NotFound, tests.update(saved.meta.id, NeedleTestInput(linde.meta.id, day, 100, 80)))
    }

    @Test
    fun `BT-10 a powdered sugar test is saved with its fields, a gross weight below the empty weight is rejected`() = runTest {
        val linde = colony()

        val saved = (tests.create(SugarTestInput(linde.meta.id, day, 1524, 830, 5)) as WriteResult.Saved).value
        val rejected = tests.create(SugarTestInput(linde.meta.id, day, 800, 830, 5))

        assertEquals(listOf(saved), tests.observeSugarTests().first())
        assertEquals(saved, tests.observeSugarTest(saved.meta.id).first())
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUGAR_GROSS_BELOW_EMPTY)), rejected)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), tests.create(SugarTestInput(UUID.randomUUID(), day, 1524, 830, 5)))
    }

    @Test
    fun `BT-10 an update changes the sugar test and a deleted one is gone`() = runTest {
        val linde = colony()
        val saved = (tests.create(SugarTestInput(linde.meta.id, day, 1524, 830, 5)) as WriteResult.Saved).value
        later()

        val changed = (tests.update(saved.meta.id, SugarTestInput(linde.meta.id, day, 1524, 830, 9)) as WriteResult.Saved).value
        tests.deleteSugarTest(saved.meta.id)

        assertEquals(9, changed.mites)
        assertEquals(2, changed.meta.version)
        assertNull(tests.observeSugarTest(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, tests.deleteSugarTest(saved.meta.id))
    }

    @Test
    fun `BT-11 HM-25 deleting a colony deletes its tests with it`() = runTest {
        val linde = colony()
        val akazie = colony("Akazie")
        tests.create(NeedleTestInput(linde.meta.id, day, 100, 70))
        tests.create(SugarTestInput(linde.meta.id, day, 1524, 830, 5))
        val kept = (tests.create(NeedleTestInput(akazie.meta.id, day, 100, 70)) as WriteResult.Saved).value

        colonies.delete(linde.meta.id)

        assertEquals(listOf(kept), tests.observeNeedleTests().first())
        assertEquals(emptyList<Any>(), tests.observeSugarTests().first())
    }
}
