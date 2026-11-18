package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.AssignPlan
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory queens and assignments with the rules of [QueenInput] and [Queens]; "today" is [TODAY]. Colonies are not checked. */
class FakeQueenRepository : QueenRepository {
    val queens = MutableStateFlow<List<Queen>>(emptyList())
    val assignments = MutableStateFlow<List<QueenAssignment>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<Queen>> = queens.map { list ->
        list.sortedWith(compareBy<Queen> { it.status != QueenStatus.ACTIVE }.thenByDescending { it.year ?: Int.MIN_VALUE })
    }

    override fun observe(id: UUID): Flow<Queen?> = queens.map { list -> list.find { it.meta.id == id } }

    override fun observeAssignments(): Flow<List<QueenAssignment>> = assignments

    override suspend fun create(input: QueenInput, assignTo: QueenPlacing?): WriteResult<Queen> {
        val queen = when (val checked = check(input, testMeta())) {
            is Validated.Invalid -> return WriteResult.Rejected(checked.errors)
            is Validated.Valid -> checked.value
        }
        if (assignTo != null) {
            val plan = Queens.assign(queen.meta.id, assignTo.colonyId, assignTo.from, TODAY, assignments.value)
            if (plan is AssignPlan.Rejected) return WriteResult.Rejected(plan.errors)
        }
        queens.value = queens.value + queen
        if (assignTo != null) assign(queen.meta.id, assignTo)
        return WriteResult.Saved(queen)
    }

    override suspend fun update(id: UUID, input: QueenInput): WriteResult<Queen> {
        val existing = queens.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val checked = check(input, existing.meta.touch(CHANGED_AT, TEST_DEVICE))) {
            is Validated.Invalid -> WriteResult.Rejected(checked.errors)
            is Validated.Valid -> {
                replace(checked.value)
                WriteResult.Saved(checked.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (queens.value.none { it.meta.id == id }) return WriteResult.NotFound
        queens.value = queens.value.filterNot { it.meta.id == id }
        assignments.value = assignments.value.filterNot { it.queenId == id }
        deleted += id
        return WriteResult.Saved(Unit)
    }

    override suspend fun assign(queenId: UUID, placing: QueenPlacing): WriteResult<QueenAssignment> {
        if (queens.value.none { it.meta.id == queenId }) return WriteResult.NotFound
        val previous = Queens.current(placing.colonyId, assignments.value)
        return when (val plan = Queens.assign(queenId, placing.colonyId, placing.from, TODAY, assignments.value)) {
            is AssignPlan.Rejected -> WriteResult.Rejected(plan.errors)
            is AssignPlan.Ok -> {
                val closed = plan.closing.associateBy { it.meta.id }
                val assignment = QueenAssignment(testMeta(), placing.colonyId, queenId, placing.from)
                assignments.value = assignments.value.map { closed[it.meta.id] ?: it } + assignment
                val status = placing.previousStatus
                if (status != null && previous != null) setStatus(previous.queenId, status, placing.from)
                WriteResult.Saved(assignment)
            }
        }
    }

    override suspend fun end(colonyId: UUID, on: LocalDate, status: QueenStatus?): WriteResult<Unit> {
        val current = Queens.current(colonyId, assignments.value) ?: return WriteResult.Rejected(setOf(ValidationError.QUEEN_NOT_ASSIGNED))
        if (on > TODAY) return WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE))
        if (on < current.from) return WriteResult.Rejected(setOf(ValidationError.END_BEFORE_START))
        assignments.value = assignments.value.map { if (it.colonyId == colonyId && it.to == null) it.copy(to = on) else it }
        if (status != null) setStatus(current.queenId, status, on)
        return WriteResult.Saved(Unit)
    }

    private fun check(input: QueenInput, meta: RecordMeta): Validated<Queen> {
        val errors = buildSet {
            if (Queens.withSameNumber(queens.value, input.studbookNumber, except = meta.id) != null) add(ValidationError.QUEEN_NUMBER_TAKEN)
            val mother = input.motherId
            if (mother != null && mother != meta.id && !Queens.isAllowedMother(meta.id, mother, queens.value)) add(ValidationError.QUEEN_MOTHER_CYCLE)
        }
        return when (val own = input.toEntity(meta, TODAY)) {
            is Validated.Invalid -> Validated.Invalid(own.errors + errors)
            is Validated.Valid -> if (errors.isEmpty()) own else Validated.Invalid(errors)
        }
    }

    private fun setStatus(queenId: UUID, status: QueenStatus, on: LocalDate) {
        queens.value.find { it.meta.id == queenId }?.let { replace(it.copy(status = status, statusDate = on)) }
    }

    private fun replace(queen: Queen) {
        queens.value = queens.value.map { if (it.meta.id == queen.meta.id) queen else it }
    }
}
