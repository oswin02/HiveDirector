package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import java.util.UUID

/** BT-08: the honey a colony yielded in a calendar year. */
data class RemovalYield(
    val colonyId: UUID,
    val year: Int,
    /** Sum of the amounts of its removals in grams; removals without an amount count nothing. */
    val grams: Int,
    /** True when an estimate from combs (HV-17) is in the sum. */
    val estimated: Boolean,
    /** The yield divided by the average of the colonies with a removal that year, two places; null when that average is 0. */
    val quotient: Double?,
)

object RemovalYields {
    /** BT-08: the yield of [colonyId] in every year it has a removal, newest first. */
    fun ofColony(colonyId: UUID, removals: List<HarvestRemoval>): List<RemovalYield> {
        val live = removals.filter { !it.meta.isDeleted }
        return live.filter { it.colonyId == colonyId }.map { it.date.year }.toSortedSet(reverseOrder()).map { year ->
            val ofYear = live.filter { it.date.year == year }
            // The colonies with a removal that year, whether or not it has an amount (BT-08).
            val perColony = ofYear.groupBy { it.colonyId }.mapValues { (_, list) -> list.sumOf { (it.amount?.value ?: 0).toLong() } }
            val grams = perColony.getValue(colonyId)
            val average = perColony.values.sum().toDouble() / perColony.size
            RemovalYield(
                colonyId = colonyId,
                year = year,
                grams = grams.toInt(),
                estimated = ofYear.any { it.colonyId == colonyId && it.amount != null && !it.amountEntered },
                quotient = if (average == 0.0) null else Math.round(grams / average * 100) / 100.0,
            )
        }
    }
}
