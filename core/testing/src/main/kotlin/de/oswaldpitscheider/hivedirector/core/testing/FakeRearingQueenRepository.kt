package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingQueens
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.util.UUID

/**
 * Makes queens into the [queens] fake from the records of the other fakes, with the rules of [RearingQueens]; "today" is
 * [TODAY]. The status of a colony belongs to the real repository.
 */
class FakeRearingQueenRepository(
    private val rearing: FakeRearingRepository,
    private val queens: FakeQueenRepository,
    private val formations: FakeColonyFormationRepository = FakeColonyFormationRepository(),
) : RearingQueenRepository {
    override suspend fun create(seriesId: UUID, count: Int): WriteResult<List<Queen>> {
        val series = series(seriesId) ?: return WriteResult.NotFound
        return make(series, count, notes = null)
    }

    override suspend fun createForNuc(cellId: UUID, notes: String): WriteResult<Queen> {
        val cell = rearing.cells.value.find { it.meta.id == cellId } ?: return WriteResult.NotFound
        val series = series(cell.seriesId) ?: return WriteResult.NotFound
        if (cell.outcome != RearingOutcome.LAYING) return rejected(ValidationError.REARING_NUC_NOT_LAYING)
        if (queens.queens.value.any { it.meta.id == cell.queenId }) return rejected(ValidationError.REARING_NUC_HAS_QUEEN)
        return one(make(series, 1, notes)) { queen ->
            rearing.cells.value = rearing.cells.value.map { if (it.meta.id == cellId) it.copy(queenId = queen.meta.id) else it }
        }
    }

    override suspend fun createForColony(colonyId: UUID): WriteResult<Queen> {
        val formation = formations.formations.value.find { it.colonyId == colonyId && it.rearingSeriesId != null } ?: return WriteResult.NotFound
        val series = formation.rearingSeriesId?.let(::series) ?: return WriteResult.NotFound
        if (Queens.current(colonyId, queens.assignments.value) != null) return rejected(ValidationError.REARING_COLONY_HAS_QUEEN)
        return one(make(series, 1, notes = null)) { queen ->
            queens.assign(queen.meta.id, QueenPlacing(colonyId, RearingQueens.assignedFrom(series, formation.date, TODAY)))
        }
    }

    private fun series(id: UUID): RearingSeries? = rearing.series.value.find { it.meta.id == id }

    private fun rejected(error: ValidationError) = WriteResult.Rejected(setOf(error))

    private fun make(series: RearingSeries, count: Int, notes: String?): WriteResult<List<Queen>> {
        RearingQueens.check(series, count, queens.queens.value)?.let { return rejected(it) }
        val checked = List(count) { RearingQueens.build(series, testMeta(), TODAY, notes) }
        checked.filterIsInstance<Validated.Invalid>().firstOrNull()?.let { return WriteResult.Rejected(it.errors) }
        val made = checked.map { (it as Validated.Valid).value }
        queens.queens.value = queens.queens.value + made
        return WriteResult.Saved(made)
    }

    private suspend fun one(result: WriteResult<List<Queen>>, then: suspend (Queen) -> Unit): WriteResult<Queen> = when (result) {
        is WriteResult.Saved -> WriteResult.Saved(result.value.single().also { then(it) })
        is WriteResult.Rejected -> result
        WriteResult.NotFound -> WriteResult.NotFound
    }
}
