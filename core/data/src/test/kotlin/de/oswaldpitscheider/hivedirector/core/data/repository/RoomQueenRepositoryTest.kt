package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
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

// QN-01 to QN-13: queens and their assignments in the database.
@RunWith(AndroidJUnit4::class)
class RoomQueenRepositoryTest : DatabaseTest() {

    private val queens by lazy { RoomQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val today = LocalDate.parse("2026-06-15")

    private suspend fun queen(input: QueenInput = QueenInput(year = 2025), assignTo: QueenPlacing? = null): Queen =
        (queens.create(input, assignTo) as WriteResult.Saved).value

    private suspend fun colony(name: String): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value

    private suspend fun assignments(): List<QueenAssignment> = queens.observeAssignments().first()

    @Test
    fun `QN-01 a queen is saved with her fields and an invalid one is rejected`() = runTest {
        val saved = queen(QueenInput(studbookNumber = " BZ 7 ", year = 2024, breed = QueenBreed.CARNICA, line = "Troiseck"))

        assertEquals(saved, queens.observe(saved.meta.id).first())
        assertEquals("BZ 7", saved.studbookNumber)
        assertEquals(1, saved.meta.version)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING)), queens.create(QueenInput(notes = "x")))
    }

    @Test
    fun `QN-01 an update changes the queen and increases her version, a deleted one is gone`() = runTest {
        val saved = queen()
        later()

        val changed = (queens.update(saved.meta.id, QueenInput(year = 2024, marked = true)) as WriteResult.Saved).value
        queens.delete(saved.meta.id)

        assertEquals(2, changed.meta.version)
        assertEquals(true, changed.marked)
        assertNull(queens.observe(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, queens.update(saved.meta.id, QueenInput(year = 2024)))
    }

    @Test
    fun `QN-03 the queens are listed active first, then by year, newest first`() = runTest {
        val old = queen(QueenInput(year = 2021))
        val dead = queen(QueenInput(year = 2025, status = QueenStatus.DEAD, statusDate = today))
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
        val linde = colony("Linde")
        val first = queen(assignTo = QueenPlacing(linde.meta.id, LocalDate.parse("2026-04-01")))
        later()

        val second = queen(QueenInput(year = 2026), QueenPlacing(linde.meta.id, LocalDate.parse("2026-06-01"), previousStatus = QueenStatus.REPLACED))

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
        val linde = colony("Linde")
        val bach = colony("Bach")
        val moving = queen(assignTo = QueenPlacing(linde.meta.id, LocalDate.parse("2026-04-01")))
        later()

        val moved = (queens.assign(moving.meta.id, QueenPlacing(bach.meta.id, today)) as WriteResult.Saved).value

        assertEquals(bach.meta.id, moved.colonyId)
        assertEquals(listOf(today, null), assignments().sortedBy { it.from }.map { it.to })
        assertEquals(1, assignments().count { it.to == null })
        assertEquals(QueenStatus.ACTIVE, queens.observe(moving.meta.id).first()?.status)
    }

    @Test
    fun `QN-10 assigning is rejected for a missing queen or colony, a date in the future or the queen already there`() = runTest {
        val linde = colony("Linde")
        val q = queen(assignTo = QueenPlacing(linde.meta.id, today))

        assertEquals(WriteResult.NotFound, queens.assign(UUID.randomUUID(), QueenPlacing(linde.meta.id, today)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), queens.assign(q.meta.id, QueenPlacing(UUID.randomUUID(), today)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), queens.assign(queen().meta.id, QueenPlacing(linde.meta.id, today.plusDays(1))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_ALREADY_ASSIGNED)), queens.assign(q.meta.id, QueenPlacing(linde.meta.id, today)))
    }

    @Test
    fun `QN-13 ending an assignment because the queen died sets her status that day, unless declined`() = runTest {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val dying = queen(assignTo = QueenPlacing(linde.meta.id, LocalDate.parse("2026-04-01")))
        val kept = queen(assignTo = QueenPlacing(bach.meta.id, LocalDate.parse("2026-04-01")))

        queens.end(linde.meta.id, today, QueenStatus.DEAD)
        queens.end(bach.meta.id, today, null)

        assertEquals(QueenStatus.DEAD to today, queens.observe(dying.meta.id).first()!!.let { it.status to it.statusDate })
        assertEquals(QueenStatus.ACTIVE, queens.observe(kept.meta.id).first()!!.status)
        assertTrue(assignments().all { it.to == today })
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUEEN_NOT_ASSIGNED)), queens.end(linde.meta.id, today, null))
    }

    @Test
    fun `deleting a queen deletes her assignments with her, the colony stays`() = runTest {
        val linde = colony("Linde")
        val q = queen(assignTo = QueenPlacing(linde.meta.id, today))

        queens.delete(q.meta.id)

        assertEquals(emptyList<QueenAssignment>(), assignments())
        assertEquals(linde.meta.id, colonies.observe(linde.meta.id).first()?.meta?.id)
    }

    @Test
    fun `HM-25 deleting a colony deletes its assignments, the queen stays`() = runTest {
        val linde = colony("Linde")
        val q = queen(assignTo = QueenPlacing(linde.meta.id, today))

        colonies.delete(linde.meta.id)

        assertEquals(emptyList<QueenAssignment>(), assignments())
        assertEquals(q, queens.observe(q.meta.id).first())
    }

    @Test
    fun `RS-19 editing a queen made from a series keeps the series`() = runTest {
        val saved = queen()
        val series = UUID(7, 7)
        db.openHelper.writableDatabase.execSQL("UPDATE queen SET rearingSeriesId = '$series' WHERE id = '${saved.meta.id}'")
        later()

        val changed = (queens.update(saved.meta.id, QueenInput(year = 2024, marked = true)) as WriteResult.Saved).value

        assertEquals(series, changed.rearingSeriesId)
        assertEquals(changed, queens.observe(saved.meta.id).first())
    }
}
