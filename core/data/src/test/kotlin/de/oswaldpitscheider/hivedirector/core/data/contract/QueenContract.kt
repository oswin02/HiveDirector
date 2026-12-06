package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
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

/** The cases every [QueenRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class QueenContract {
    protected abstract fun repository(): QueenRepository

    /** A colony a queen can head. */
    protected abstract suspend fun newColony(): UUID

    private val queens by lazy { repository() }

    private val april = LocalDate.parse("2026-04-01")

    private suspend fun queen(input: QueenInput = QueenInput(year = 2025), assignTo: QueenPlacing? = null): Queen =
        (queens.create(input, assignTo) as WriteResult.Saved).value

    private suspend fun assignments(): List<QueenAssignment> = queens.observeAssignments().first()

    @Test
    fun `QN-01 a queen is saved with her fields`() = runTest {
        val saved = queen(QueenInput(studbookNumber = " BZ 7 ", year = 2024, breed = QueenBreed.CARNICA, line = "Troiseck"))

        assertEquals(saved, queens.observe(saved.meta.id).first())
        assertEquals("BZ 7", saved.studbookNumber)
        assertEquals(2024, saved.year)
        assertEquals(QueenBreed.CARNICA, saved.breed)
        assertEquals("Troiseck", saved.line)
        assertEquals(QueenStatus.ACTIVE, saved.status)
    }

    @Test
    fun `QN-01 a queen without year and number is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING)), queens.create(QueenInput(notes = "x")))
        assertEquals(emptyList<Queen>(), queens.observeAll().first())
    }

    @Test
    fun `QN-03 a status date in the future is rejected`() = runTest {
        val input = QueenInput(year = 2025, status = QueenStatus.DEAD, statusDate = TODAY.plusDays(1))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), queens.create(input))
    }

    @Test
    fun `QN-01 an update changes the queen, a deleted one is gone`() = runTest {
        val saved = queen()

        val changed = (queens.update(saved.meta.id, QueenInput(year = 2024, marked = true)) as WriteResult.Saved).value
        assertEquals(saved.meta.id, changed.meta.id)
        assertEquals(true, changed.marked)
        assertEquals(changed, queens.observe(saved.meta.id).first())

        assertEquals(WriteResult.Saved(Unit), queens.delete(saved.meta.id))

        assertNull(queens.observe(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, queens.update(saved.meta.id, QueenInput(year = 2024)))
        assertEquals(WriteResult.NotFound, queens.delete(saved.meta.id))
    }

    @Test
    fun `QN-01 an invalid update is rejected and the queen stays as it was`() = runTest {
        val saved = queen()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING)), queens.update(saved.meta.id, QueenInput()))
        assertEquals(saved, queens.observe(saved.meta.id).first())
    }

    @Test
    fun `QN-03 the queens are listed active first, then by year, newest first`() = runTest {
        val old = queen(QueenInput(year = 2021))
        val dead = queen(QueenInput(year = 2025, status = QueenStatus.DEAD, statusDate = TODAY))
        val young = queen(QueenInput(year = 2024))

        assertEquals(listOf(young, old, dead), queens.observeAll().first())
    }

    @Test
    fun `QN-04 a stud-book number that another live queen has is rejected, ignoring case and spaces`() = runTest {
        val first = queen(QueenInput(studbookNumber = "BZ 12-2025"))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_NUMBER_TAKEN)), queens.create(QueenInput(studbookNumber = "bz12-2025")))
        assertTrue(queens.update(first.meta.id, QueenInput(studbookNumber = "BZ 12-2025", year = 2025)) is WriteResult.Saved)
        queens.delete(first.meta.id)
        assertTrue(queens.create(QueenInput(studbookNumber = "bz12-2025")) is WriteResult.Saved)
    }

    @Test
    fun `QN-05 a queen cannot become the mother of her own ancestor`() = runTest {
        val grandmother = queen(QueenInput(year = 2020))
        val mother = queen(QueenInput(year = 2022, motherId = grandmother.meta.id))
        val daughter = queen(QueenInput(year = 2024, motherId = mother.meta.id))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.QUEEN_MOTHER_CYCLE)),
            queens.update(grandmother.meta.id, QueenInput(year = 2020, motherId = daughter.meta.id)),
        )
    }

    @Test
    fun `QN-10 a new queen from a colony heads it from her start, and a second one closes the first`() = runTest {
        val linde = newColony()
        val first = queen(assignTo = QueenPlacing(linde, april))

        val second = queen(QueenInput(year = 2026), QueenPlacing(linde, LocalDate.parse("2026-06-01"), previousStatus = QueenStatus.REPLACED))

        val all = assignments().associateBy { it.queenId }
        assertEquals(LocalDate.parse("2026-06-01"), all.getValue(first.meta.id).to)
        assertNull(all.getValue(second.meta.id).to)
        assertEquals(LocalDate.parse("2026-06-01"), all.getValue(second.meta.id).from)
        val replaced = queens.observe(first.meta.id).first()!!
        assertEquals(QueenStatus.REPLACED, replaced.status)
        assertEquals(LocalDate.parse("2026-06-01"), replaced.statusDate)
    }

    @Test
    fun `QN-12 moving a queen closes her assignment, the old colony has no queen, she keeps her record`() = runTest {
        val linde = newColony()
        val bach = newColony()
        val moving = queen(assignTo = QueenPlacing(linde, april))

        val moved = (queens.assign(moving.meta.id, QueenPlacing(bach, TODAY)) as WriteResult.Saved).value

        assertEquals(bach, moved.colonyId)
        assertEquals(listOf(TODAY, null), assignments().sortedBy { it.from }.map { it.to })
        assertEquals(1, assignments().count { it.to == null })
        assertEquals(QueenStatus.ACTIVE, queens.observe(moving.meta.id).first()?.status)
    }

    @Test
    fun `QN-10 assigning is rejected for a missing queen, a date in the future or the queen already there`() = runTest {
        val linde = newColony()
        val q = queen(assignTo = QueenPlacing(linde, TODAY))

        assertEquals(WriteResult.NotFound, queens.assign(UUID(9, 9), QueenPlacing(linde, TODAY)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), queens.assign(queen().meta.id, QueenPlacing(linde, TODAY.plusDays(1))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_ALREADY_ASSIGNED)), queens.assign(q.meta.id, QueenPlacing(linde, TODAY)))
    }

    @Test
    fun `QN-13 ending an assignment because the queen died sets her status that day, unless declined`() = runTest {
        val linde = newColony()
        val bach = newColony()
        val dying = queen(assignTo = QueenPlacing(linde, april))
        val kept = queen(assignTo = QueenPlacing(bach, april))

        queens.end(linde, TODAY, QueenStatus.DEAD)
        queens.end(bach, TODAY, null)

        assertEquals(QueenStatus.DEAD to TODAY, queens.observe(dying.meta.id).first()!!.let { it.status to it.statusDate })
        assertEquals(QueenStatus.ACTIVE, queens.observe(kept.meta.id).first()!!.status)
        assertTrue(assignments().all { it.to == TODAY })
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_NOT_ASSIGNED)), queens.end(linde, TODAY, null))
    }

    @Test
    fun `QN-13 an assignment cannot end in the future or before it started`() = runTest {
        val linde = newColony()
        queen(assignTo = QueenPlacing(linde, april))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), queens.end(linde, TODAY.plusDays(1), null))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.END_BEFORE_START)), queens.end(linde, april.minusDays(1), null))
        assertTrue(assignments().all { it.to == null })
    }

    @Test
    fun `deleting a queen deletes her assignments with her`() = runTest {
        val q = queen(assignTo = QueenPlacing(newColony(), TODAY))

        queens.delete(q.meta.id)

        assertEquals(emptyList<QueenAssignment>(), assignments())
    }
}

class FakeQueenContractTest : QueenContract() {
    override fun repository(): QueenRepository = FakeQueenRepository()

    // The fake does not check that the colony exists; that rule stays in the Room test.
    override suspend fun newColony(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomQueenContractTest : QueenContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): QueenRepository = RoomQueenRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newColony(): UUID =
        (RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ColonyInput("Linde")) as WriteResult.Saved).value.meta.id
}
