package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// CF-14: which tasks follow a formation, and after how many days.
class FormationFollowUpsTest {
    private fun of(kind: FormationKind, given: QueenGiven = QueenGiven.NONE) = FormationFollowUps.of(kind, given).map { it.task to it.days }

    @Test
    fun `CF-14 a split with an accepted queen, a cell or none`() {
        assertEquals(listOf(FollowUpTask.QUEEN_ACCEPTED to 3, FollowUpTask.LOOK_FOR_EGGS to 14), of(FormationKind.BROOD_SPLIT, QueenGiven.QUEEN))
        assertEquals(listOf(FollowUpTask.QUEEN_HATCHED to 12, FollowUpTask.LOOK_FOR_EGGS to 28), of(FormationKind.FLYING_SPLIT, QueenGiven.CELL))
        assertEquals(listOf(FollowUpTask.QUEEN_CELLS to 9, FollowUpTask.LOOK_FOR_EGGS to 35), of(FormationKind.BROOD_SPLIT, QueenGiven.NONE))
    }

    @Test
    fun `CF-14 the swarms of combs ignore the queen`() {
        val expected = listOf(FollowUpTask.COMBS_AND_FEEDING to 7, FollowUpTask.LOOK_FOR_EGGS to 14)
        assertEquals(expected, of(FormationKind.ARTIFICIAL_SWARM, QueenGiven.CELL))
        assertEquals(expected, of(FormationKind.SHAKEN_SWARM, QueenGiven.QUEEN))
    }

    @Test
    fun `CF-14 a swarm caught, a purchase and a package get one check, a merge too`() {
        for (kind in listOf(FormationKind.SWARM_CAUGHT, FormationKind.PURCHASED, FormationKind.PACKAGE)) {
            assertEquals(listOf(FollowUpTask.QUEEN_BROOD_STORES to 7), of(kind, QueenGiven.QUEEN))
        }
        assertEquals(listOf(FollowUpTask.MERGED_COLONY to 7), of(FormationKind.MERGE))
    }
}
