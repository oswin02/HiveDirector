package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import java.time.LocalDate
import java.util.UUID

/** BT-04, BT-05: what the inspections of one colony in one year say about its breeding traits. */
data class SeasonTraits(
    val year: Int,
    /** Average of the gentleness scores, one decimal place; null without one. */
    val gentleness: Double?,
    /** Average of the calmness scores, one decimal place; null without one. */
    val calmness: Double?,
    /** Inspections of the year with a gentleness or a calmness score. */
    val recordings: Int,
    /** BT-05: the lowest swarm tendency; null without one. */
    val swarmTendency: TraitScore?,
) {
    /** BT-04: the guide asks for 4 to 5 recordings. */
    val belowGuide: Boolean get() = recordings < BreedingTraits.GUIDE_RECORDINGS
}

object BreedingTraits {
    /** Recordings per season the guide asks for at least (BT-04). */
    const val GUIDE_RECORDINGS = 4

    /** BT-04, BT-05: the traits of [colonyId] in the calendar [year], or null when no inspection of it has a trait. */
    fun season(colonyId: UUID, year: Int, inspections: List<Inspection>): SeasonTraits? {
        val ofYear = inspections.filter { it.colonyId == colonyId && it.date.year == year && !it.meta.isDeleted }
        val gentleness = ofYear.mapNotNull { it.gentleness }
        val calmness = ofYear.mapNotNull { it.calmness }
        // BT-05: emergency and supersedure cells say nothing about the swarming urge (guide 2.6).
        val swarm = ofYear.filter { it.queenCells != QueenCells.EMERGENCY && it.queenCells != QueenCells.SUPERSEDURE }.mapNotNull { it.swarmTendency }
        val recordings = ofYear.count { it.gentleness != null || it.calmness != null }
        if (gentleness.isEmpty() && calmness.isEmpty() && swarm.isEmpty()) return null
        return SeasonTraits(year, average(gentleness), average(calmness), recordings, swarm.minByOrNull { it.halves })
    }

    private fun average(scores: List<TraitScore>): Double? =
        if (scores.isEmpty()) null else Math.round(scores.sumOf { it.halves } / 2.0 / scores.size * 10) / 10.0

    /** The year to show: the year of [today] if it has traits, else the latest year that has; null if none. */
    fun latest(colonyId: UUID, today: LocalDate, inspections: List<Inspection>): SeasonTraits? {
        val years = inspections.filter { it.colonyId == colonyId }.map { it.date.year }.toSet().sortedDescending()
        return years.filter { it <= today.year }.firstNotNullOfOrNull { season(colonyId, it, inspections) }
    }
}
