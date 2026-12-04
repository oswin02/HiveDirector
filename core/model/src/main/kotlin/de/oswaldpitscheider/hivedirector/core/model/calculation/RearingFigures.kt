package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries

/** RS-13: the numbers of several series added up, each null when no series has it, and the rates over them. */
data class RearingTotals(
    val grafted: Int? = null,
    val accepted: Int? = null,
    val capped: Int? = null,
    val hatched: Int? = null,
    val laying: Int? = null,
    val acceptanceRate: Int? = null,
    val successRate: Int? = null,
)

/** Rates and totals of rearing series (RS-12, RS-13). */
object RearingFigures {
    /**
     * RS-16: [series] with the laying queens as they count: the mating nucs among [cells] with that outcome when it has
     * nucs, the typed number otherwise. Rates and totals are taken from the result.
     */
    fun withNucs(series: RearingSeries, cells: List<RearingCell>): RearingSeries {
        val own = cells.filter { it.seriesId == series.meta.id }
        return if (own.isEmpty()) series else series.copy(laying = own.count { it.outcome == RearingOutcome.LAYING })
    }

    /** RS-12: accepted of grafted in percent, or null. */
    fun acceptanceRate(series: RearingSeries): Int? = percent(series.accepted, series.grafted)

    /** RS-12: laying of grafted in percent, or null. */
    fun successRate(series: RearingSeries): Int? = percent(series.laying, series.grafted)

    /** RS-13: over the series that are not cancelled; a series counts in a rate only when it has both values. */
    fun totals(series: List<RearingSeries>): RearingTotals {
        val counted = series.filter { it.cancelledDate == null }
        fun sum(value: (RearingSeries) -> Int?) = counted.mapNotNull(value).takeIf { it.isNotEmpty() }?.sum()
        fun rate(value: (RearingSeries) -> Int?): Int? {
            val both = counted.filter { value(it) != null && it.grafted != null }
            return percent(both.sumOf { value(it) ?: 0 }.takeIf { both.isNotEmpty() }, both.sumOf { it.grafted ?: 0 })
        }
        return RearingTotals(
            grafted = sum { it.grafted },
            accepted = sum { it.accepted },
            capped = sum { it.capped },
            hatched = sum { it.hatched },
            laying = sum { it.laying },
            acceptanceRate = rate { it.accepted },
            successRate = rate { it.laying },
        )
    }

    /** RS-12: [part] of [whole] in percent, rounded half up; null without both values or with a [whole] of 0. */
    private fun percent(part: Int?, whole: Int?): Int? {
        if (part == null || whole == null || whole == 0) return null
        return Math.round(part * 100.0 / whole).toInt()
    }
}
