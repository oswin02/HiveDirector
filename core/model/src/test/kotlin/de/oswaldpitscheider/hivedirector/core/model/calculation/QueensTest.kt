package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// QN-04, QN-05, QN-08 to QN-15, QN-18: queens, their pedigree and their assignments to colonies.
class QueensTest {

    private val today = LocalDate.of(2026, 11, 18)
    private val colony = UUID.randomUUID()
    private val other = UUID.randomUUID()

    private fun queen(year: Int? = 2025, number: String? = null, mother: Queen? = null, motherText: String? = null) =
        Queen(testMeta(), studbookNumber = number, year = year, motherId = mother?.meta?.id, motherText = motherText)

    private fun assignment(queen: Queen, colonyId: UUID, from: String, to: String? = null) =
        QueenAssignment(testMeta(), colonyId, queen.meta.id, LocalDate.parse(from), to?.let(LocalDate::parse))

    @Test
    fun `QN-04 the number is compared without case and spaces, deleted queens and the queen herself do not count`() {
        val first = queen(number = "BZ 12-2025")
        val deleted = queen(number = "X1").let { it.copy(meta = it.meta.delete(Instant.parse("2026-06-01T00:00:00Z"), TEST_DEVICE)) }
        val queens = listOf(first, deleted)

        assertEquals(first, Queens.withSameNumber(queens, "bz12-2025", except = null))
        assertEquals(first, Queens.withSameNumber(queens, " Bz 12 - 2025 ".replace(" - ", "-"), except = null))
        assertNull(Queens.withSameNumber(queens, "BZ 12-2025", except = first.meta.id))
        assertNull(Queens.withSameNumber(queens, "x1", except = null))
        assertNull(Queens.withSameNumber(queens, null, except = null))
        assertNull(Queens.withSameNumber(queens, "  ", except = null))
    }

    @Test
    fun `QN-05 the mother cannot be the queen herself or one of her descendants`() {
        val grandmother = queen(2020)
        val mother = queen(2022, mother = grandmother)
        val daughter = queen(2024, mother = mother)
        val stranger = queen(2021)
        val queens = listOf(grandmother, mother, daughter, stranger)

        assertFalse(Queens.isAllowedMother(mother.meta.id, mother.meta.id, queens))
        assertFalse(Queens.isAllowedMother(grandmother.meta.id, daughter.meta.id, queens))
        assertFalse(Queens.isAllowedMother(grandmother.meta.id, mother.meta.id, queens))
        assertTrue(Queens.isAllowedMother(daughter.meta.id, stranger.meta.id, queens))
        assertTrue(Queens.isAllowedMother(stranger.meta.id, daughter.meta.id, queens))
    }

    @Test
    fun `QN-08 the pedigree lists mother and grandmothers up to 5 generations, a mother from outside ends it`() {
        val chain = generateSequence(queen(2000, motherText = "Breeder Huber")) { queen(it.year!! + 1, mother = it) }.take(8).toList()
        val youngest = chain.last()

        val pedigree = Queens.pedigree(youngest, chain)

        assertEquals(listOf(2006, 2005, 2004, 2003, 2002), pedigree.map { it.year })
        assertEquals(listOf(2000), Queens.pedigree(chain[1], chain).map { it.year })
        assertEquals(emptyList<Queen>(), Queens.pedigree(chain[0], chain))
    }

    @Test
    fun `QN-08 a mother that is not there ends the pedigree`() {
        val missing = queen(2020)
        val daughter = queen(2022, mother = missing)

        assertEquals(emptyList<Queen>(), Queens.pedigree(daughter, listOf(daughter)))
    }

    @Test
    fun `QN-09 the daughters of a queen are her live queens with her as mother`() {
        val mother = queen(2020)
        val a = queen(2022, mother = mother)
        val b = queen(2023, mother = mother)
        val gone = queen(2024, mother = mother).let { it.copy(meta = it.meta.delete(Instant.parse("2026-06-01T00:00:00Z"), TEST_DEVICE)) }

        assertEquals(setOf(a, b), Queens.daughters(mother.meta.id, listOf(mother, a, b, gone, queen(2021))).toSet())
    }

    @Test
    fun `QN-10 assigning a queen closes the open assignment of the colony on the new start date`() {
        val old = queen(2022)
        val new = queen(2025)
        val current = assignment(old, colony, "2023-04-01")

        val plan = Queens.assign(new.meta.id, colony, LocalDate.parse("2026-05-10"), today, listOf(current)) as AssignPlan.Ok

        assertEquals(listOf(current.copy(to = LocalDate.parse("2026-05-10"))), plan.closing)
    }

    @Test
    fun `QN-10 a colony without a queen gets one without closing anything`() {
        val plan = Queens.assign(queen().meta.id, colony, today, today, emptyList())

        assertEquals(AssignPlan.Ok(emptyList()), plan)
    }

    @Test
    fun `QN-12 moving a queen closes her assignment in the old colony on the same day`() {
        val moving = queen(2024)
        val there = queen(2023)
        val inOld = assignment(moving, other, "2025-04-01")
        val inNew = assignment(there, colony, "2025-03-01")

        val plan = Queens.assign(moving.meta.id, colony, today, today, listOf(inOld, inNew)) as AssignPlan.Ok

        assertEquals(setOf(inOld.copy(to = today), inNew.copy(to = today)), plan.closing.toSet())
    }

    @Test
    fun `QN-10 an assignment in the future, before the start it closes, or of the queen already there is rejected`() {
        val q = queen()
        val current = assignment(q, colony, "2026-05-01")

        assertEquals(
            AssignPlan.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            Queens.assign(queen().meta.id, other, today.plusDays(1), today, emptyList()),
        )
        assertEquals(
            AssignPlan.Rejected(setOf(ValidationError.END_BEFORE_START)),
            Queens.assign(queen().meta.id, colony, LocalDate.parse("2026-04-30"), today, listOf(current)),
        )
        assertEquals(
            AssignPlan.Rejected(setOf(ValidationError.QUEEN_ALREADY_ASSIGNED)),
            Queens.assign(q.meta.id, colony, today, today, listOf(current)),
        )
    }

    @Test
    fun `QN-11 the history of a colony is newest first, the current queen is the open one`() {
        val a = assignment(queen(), colony, "2022-04-01", "2024-05-01")
        val b = assignment(queen(), colony, "2024-05-01")
        val elsewhere = assignment(queen(), other, "2025-01-01")

        assertEquals(listOf(b, a), Queens.history(colony, listOf(a, elsewhere, b)))
        assertEquals(b, Queens.current(colony, listOf(a, b, elsewhere)))
        assertNull(Queens.current(colony, listOf(a, elsewhere)))
    }

    @Test
    fun `QN-14 the queen on a date is the one whose assignment covers it, on a change day the new one`() {
        val first = assignment(queen(), colony, "2024-04-01", "2025-06-10")
        val second = assignment(queen(), colony, "2025-06-10")
        val all = listOf(first, second)

        assertNull(Queens.on(colony, LocalDate.parse("2024-03-31"), all))
        assertEquals(first, Queens.on(colony, LocalDate.parse("2025-06-09"), all))
        assertEquals(second, Queens.on(colony, LocalDate.parse("2025-06-10"), all))
        assertEquals(second, Queens.on(colony, today, all))
    }

    @Test
    fun `QN-18 with two open assignments of a colony after a sync, the one with the latest start is current`() {
        val earlier = assignment(queen(), colony, "2025-04-01")
        val later = assignment(queen(), colony, "2025-07-01")
        val q = queen()
        val queenEarlier = assignment(q, other, "2025-01-01")
        val queenLater = assignment(q, colony, "2025-02-01")

        assertEquals(later, Queens.current(colony, listOf(later, earlier)))
        assertEquals(later, Queens.on(colony, today, listOf(earlier, later)))
        assertEquals(queenLater, Queens.currentOfQueen(q.meta.id, listOf(queenEarlier, queenLater)))
        assertEquals(mapOf(colony to later, other to queenEarlier), Queens.currentByColony(listOf(earlier, later, queenEarlier, queenLater.copy(to = today))))
    }

    @Test
    fun `QN-15 a colony with queen fields gives a queen and an assignment from its earliest placement`() {
        val updated = Instant.parse("2026-03-05T23:30:00Z")
        val device = UUID.randomUUID()

        val (q, a) = Queens.takenOver(colony, 2024, true, "Calm", updated, device, listOf(LocalDate.parse("2025-05-01"), LocalDate.parse("2024-04-20")))!!

        assertEquals(Queen(RecordMeta(Queens.takenOverQueenId(colony), 1, updated, device, null), year = 2024, marked = true, notes = "Calm"), q)
        assertEquals(QueenAssignment(RecordMeta(Queens.takenOverAssignmentId(colony), 1, updated, device, null), colony, q.meta.id, LocalDate.parse("2024-04-20")), a)
    }

    @Test
    fun `QN-15 without placements the assignment starts on the UTC day of the last change, without fields there is none`() {
        val updated = Instant.parse("2026-03-05T23:30:00Z")

        assertEquals(LocalDate.parse("2026-03-05"), Queens.takenOver(colony, null, false, null, updated, TEST_DEVICE, emptyList())!!.second.from)
        assertEquals(QueenStatus.ACTIVE, Queens.takenOver(colony, null, null, "x", updated, TEST_DEVICE, emptyList())!!.first.status)
        assertNull(Queens.takenOver(colony, null, null, null, updated, TEST_DEVICE, emptyList()))
    }

    @Test
    fun `QN-15 the ids are derived from the colony, the same on every device and different per colony`() {
        assertEquals(Queens.takenOverQueenId(colony), Queens.takenOverQueenId(UUID.fromString(colony.toString())))
        assertNotEquals(Queens.takenOverQueenId(colony), Queens.takenOverQueenId(other))
        assertNotEquals(Queens.takenOverQueenId(colony), Queens.takenOverAssignmentId(colony))
    }
}
