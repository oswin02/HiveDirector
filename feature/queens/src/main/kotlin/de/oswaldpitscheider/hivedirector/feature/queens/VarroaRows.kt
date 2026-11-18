package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.calculation.VarroaTests
import java.time.LocalDate
import java.util.UUID

/** BT-09, BT-10: what a test shows as its result. */
sealed interface VarroaResult {
    data class Needle(val tested: Int, val cleared: Int, val percent: Double) : VarroaResult

    /** [infestation] is null when the bees weigh nothing. */
    data class Sugar(val mites: Int, val bees: Int, val infestation: Double?) : VarroaResult
}

/** BT-11: a test with the queen of its day (QN-14). */
data class VarroaRow(val id: UUID, val colonyId: UUID, val date: LocalDate, val queen: QueenOption?, val result: VarroaResult)

/** BT-11: the tests as rows, newest first, each with the queen who headed its colony on its date. */
internal fun varroaRows(
    needleTests: List<NeedleTest>,
    sugarTests: List<SugarTest>,
    assignments: List<QueenAssignment>,
    queens: List<Queen>,
): List<VarroaRow> {
    val byId = queens.associateBy { it.meta.id }
    fun queenOn(colonyId: UUID, date: LocalDate) = Queens.on(colonyId, date, assignments)?.let { byId[it.queenId] }?.option()
    val needles = needleTests.map {
        VarroaRow(it.meta.id, it.colonyId, it.date, queenOn(it.colonyId, it.date), VarroaResult.Needle(it.cellsTested, it.cellsCleared, VarroaTests.clearedPercent(it)))
    }
    val sugars = sugarTests.map {
        VarroaRow(it.meta.id, it.colonyId, it.date, queenOn(it.colonyId, it.date), VarroaResult.Sugar(it.mites, VarroaTests.bees(it), VarroaTests.infestationPercent(it)))
    }
    return (needles + sugars).sortedByDescending { it.date }
}
