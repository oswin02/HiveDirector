package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.util.UUID

/** BT-07: the winter hardiness of a colony: out-wintering divided by in-wintering, and its score of 1 to 4. */
data class WinterHardiness(val quotient: Double, val score: Int)

object BreedingAssessments {
    /** BT-06: the id of the assessment of a colony and year; the same on every device. */
    fun id(colonyId: UUID, year: Int): UUID = UUID.nameUUIDFromBytes("hivedirector-breeding-assessment:$colonyId:$year".toByteArray())

    /** BT-07: null without both values or with an in-wintering of 0. The score is the nearest of 4 (1.0), 3 (0.75), 2 (0.5) and 1 (0.25 or less). */
    fun winterHardiness(winteringIn: Int?, winteringOut: Int?): WinterHardiness? {
        if (winteringIn == null || winteringOut == null || winteringIn <= 0) return null
        // The limits lie halfway between the scores, 7/8, 5/8 and 3/8, compared without fractions.
        val score = when {
            winteringOut * 8 >= winteringIn * 7 -> 4
            winteringOut * 8 >= winteringIn * 5 -> 3
            winteringOut * 8 >= winteringIn * 3 -> 2
            else -> 1
        }
        return WinterHardiness(winteringOut.toDouble() / winteringIn, score)
    }
}
