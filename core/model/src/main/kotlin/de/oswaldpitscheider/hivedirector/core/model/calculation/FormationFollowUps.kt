package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven

/** CF-14: the tasks that follow a formation. */
enum class FollowUpTask { QUEEN_ACCEPTED, QUEEN_HATCHED, QUEEN_CELLS, LOOK_FOR_EGGS, COMBS_AND_FEEDING, QUEEN_BROOD_STORES, MERGED_COLONY }

/** A task and the days after the formation it is due. */
data class FollowUp(val task: FollowUpTask, val days: Int)

object FormationFollowUps {
    /** CF-14: interim values that wait for the owner's check (open questions, Colony Formation M30). */
    fun of(kind: FormationKind, queenGiven: QueenGiven): List<FollowUp> = when (kind) {
        FormationKind.ARTIFICIAL_SWARM, FormationKind.SHAKEN_SWARM ->
            listOf(FollowUp(FollowUpTask.COMBS_AND_FEEDING, 7), FollowUp(FollowUpTask.LOOK_FOR_EGGS, 14))
        FormationKind.BROOD_SPLIT, FormationKind.FLYING_SPLIT -> when (queenGiven) {
            QueenGiven.QUEEN -> listOf(FollowUp(FollowUpTask.QUEEN_ACCEPTED, 3), FollowUp(FollowUpTask.LOOK_FOR_EGGS, 14))
            QueenGiven.CELL -> listOf(FollowUp(FollowUpTask.QUEEN_HATCHED, 12), FollowUp(FollowUpTask.LOOK_FOR_EGGS, 28))
            QueenGiven.NONE -> listOf(FollowUp(FollowUpTask.QUEEN_CELLS, 9), FollowUp(FollowUpTask.LOOK_FOR_EGGS, 35))
        }
        FormationKind.SWARM_CAUGHT, FormationKind.PURCHASED, FormationKind.PACKAGE -> listOf(FollowUp(FollowUpTask.QUEEN_BROOD_STORES, 7))
        FormationKind.MERGE -> listOf(FollowUp(FollowUpTask.MERGED_COLONY, 7))
    }
}
