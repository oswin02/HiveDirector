package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/** Rules of queens and their assignments to colonies (QN-04, QN-05, QN-08 to QN-15, QN-18). */
object Queens {
    /** QN-08: how many generations of mothers the pedigree shows (until the open question is answered). */
    const val PEDIGREE_GENERATIONS = 5

    /** QN-04: the stud-book number as compared, without spaces and case. */
    fun normalizedNumber(number: String): String = number.filterNot(Char::isWhitespace).lowercase()

    /** QN-04: a live queen other than [except] with the same stud-book number as [number]. */
    fun withSameNumber(queens: List<Queen>, number: String?, except: UUID?): Queen? {
        val wanted = number?.let(::normalizedNumber)?.ifEmpty { null } ?: return null
        return queens.live().firstOrNull { it.meta.id != except && it.studbookNumber?.let(::normalizedNumber) == wanted }
    }

    /** QN-08: mother, grandmother and so on, as far as they are own queens, at most [generations]. */
    fun pedigree(queen: Queen, queens: List<Queen>, generations: Int = PEDIGREE_GENERATIONS): List<Queen> {
        val byId = queens.live().associateBy { it.meta.id }
        val seen = mutableSetOf(queen.meta.id)
        return generateSequence(queen) { child -> child.motherId?.let(byId::get)?.takeIf { seen.add(it.meta.id) } }
            .drop(1).take(generations).toList()
    }

    /** QN-05: whether [motherId] may be the mother of [queenId]: not the queen herself and none of her descendants. */
    fun isAllowedMother(queenId: UUID, motherId: UUID, queens: List<Queen>): Boolean {
        if (motherId == queenId) return false
        val byId = queens.live().associateBy { it.meta.id }
        val seen = mutableSetOf<UUID>()
        var ancestor: UUID? = byId[motherId]?.motherId
        while (ancestor != null && seen.add(ancestor)) {
            if (ancestor == queenId) return false
            ancestor = byId[ancestor]?.motherId
        }
        return true
    }

    /** QN-09: the live daughters of a queen. */
    fun daughters(queenId: UUID, queens: List<Queen>): List<Queen> = queens.live().filter { it.motherId == queenId }

    /** QN-11, QN-18: the colony's open assignment; with several after a sync, the one with the latest start. */
    fun current(colonyId: UUID, assignments: List<QueenAssignment>): QueenAssignment? =
        assignments.live().filter { it.colonyId == colonyId && it.to == null }.maxByOrNull { it.from }

    /** QN-16, QN-18: the current assignment of every colony that has one, in one pass for long lists (LO-01). */
    fun currentByColony(assignments: List<QueenAssignment>): Map<UUID, QueenAssignment> =
        assignments.live().filter { it.to == null }.groupBy { it.colonyId }.mapValues { (_, open) -> open.maxBy { it.from } }

    /** QN-12: the queen's open assignment; with several after a sync, the one with the latest start. */
    fun currentOfQueen(queenId: UUID, assignments: List<QueenAssignment>): QueenAssignment? =
        assignments.live().filter { it.queenId == queenId && it.to == null }.maxByOrNull { it.from }

    /** QN-14: the assignment that covers [date], its end not included; on a change day the new one applies. */
    fun on(colonyId: UUID, date: LocalDate, assignments: List<QueenAssignment>): QueenAssignment? =
        assignments.live().filter { it.colonyId == colonyId && it.from <= date && (it.to == null || date < it.to) }.maxByOrNull { it.from }

    /** QN-11: the live assignments of a colony, newest first. */
    fun history(colonyId: UUID, assignments: List<QueenAssignment>): List<QueenAssignment> =
        assignments.live().filter { it.colonyId == colonyId }.sortedByDescending { it.from }

    /**
     * QN-10, QN-12: what assigning [queenId] to [colonyId] from [from] changes: the open assignments of the colony and
     * of the queen are closed on [from]. Rejected for a date in the future, before the start of one it closes, or when
     * the queen heads the colony already.
     */
    fun assign(queenId: UUID, colonyId: UUID, from: LocalDate, today: LocalDate, assignments: List<QueenAssignment>): AssignPlan {
        val open = assignments.live().filter { it.to == null && (it.colonyId == colonyId || it.queenId == queenId) }
        val errors = buildSet {
            if (from > today) add(ValidationError.DATE_IN_FUTURE)
            if (open.any { it.colonyId == colonyId && it.queenId == queenId }) add(ValidationError.QUEEN_ALREADY_ASSIGNED)
            else if (open.any { it.from > from }) add(ValidationError.END_BEFORE_START)
        }
        return if (errors.isEmpty()) AssignPlan.Ok(open.map { it.copy(to = from) }) else AssignPlan.Rejected(errors)
    }

    /** QN-15: the id of the queen taken over from a colony's queen fields; the same on every device. */
    fun takenOverQueenId(colonyId: UUID): UUID = UUID.nameUUIDFromBytes("hivedirector-queen:$colonyId".toByteArray())

    /** QN-15: the id of the assignment of that queen. */
    fun takenOverAssignmentId(colonyId: UUID): UUID = UUID.nameUUIDFromBytes("hivedirector-queen-assignment:$colonyId".toByteArray())

    /**
     * QN-15: the queen and assignment that replace a colony's `queenYear`, `queenMarked` and `queenNotes`, or null
     * when all three are empty. The start is the earliest of [placementStarts], else the UTC date of [updatedAt].
     */
    fun takenOver(
        colonyId: UUID,
        year: Int?,
        marked: Boolean?,
        notes: String?,
        updatedAt: Instant,
        updatedBy: UUID,
        placementStarts: List<LocalDate>,
    ): Pair<Queen, QueenAssignment>? {
        if (year == null && marked == null && notes == null) return null
        fun meta(id: UUID) = RecordMeta(id, version = 1, updatedAt = updatedAt, updatedBy = updatedBy, deletedAt = null)
        val queen = Queen(meta(takenOverQueenId(colonyId)), year = year, marked = marked, notes = notes)
        val from = placementStarts.minOrNull() ?: updatedAt.atZone(ZoneOffset.UTC).toLocalDate()
        return queen to QueenAssignment(meta(takenOverAssignmentId(colonyId)), colonyId, queen.meta.id, from)
    }

    @JvmName("liveQueens")
    private fun List<Queen>.live() = filterNot { it.meta.isDeleted }

    private fun List<QueenAssignment>.live() = filterNot { it.meta.isDeleted }
}

/** The assignments to close (with their new end) or the reasons it is rejected. */
sealed interface AssignPlan {
    data class Ok(val closing: List<QueenAssignment>) : AssignPlan

    data class Rejected(val errors: Set<ValidationError>) : AssignPlan
}
