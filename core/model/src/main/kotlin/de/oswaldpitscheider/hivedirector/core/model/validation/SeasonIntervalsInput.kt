package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonPeriod
import java.time.MonthDay

/** One season period as edited in the settings; [intervalDays] is empty while not entered and ignored for a winter rest (RM-41). */
data class SeasonPeriodInput(val start: MonthDay, val intervalDays: Int?, val rest: Boolean = false)

/** Season default intervals as edited in the settings (RM-03, ADR 0016). */
data class SeasonIntervalsInput(val periods: List<SeasonPeriodInput>) {
    init {
        require(periods.size in 1..SeasonIntervals.MAX_PERIODS) { "Expected 1 to ${SeasonIntervals.MAX_PERIODS} periods, was ${periods.size}" }
    }

    /** The first problem of each row, by row index; empty when all rows are valid. */
    fun rowErrors(): Map<Int, ValidationError> = periods.withIndex().mapNotNull { (index, period) ->
        val error = when {
            period.start == LEAP_DAY -> ValidationError.SEASON_START_INVALID
            periods.take(index).any { it.start == period.start } -> ValidationError.SEASON_START_TAKEN
            period.rest -> if (index == 0 && periods.all { it.rest }) ValidationError.SEASON_NEEDS_DAYS else null
            period.intervalDays == null || period.intervalDays !in SeasonPeriod.INTERVAL_DAYS -> ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE
            else -> null
        }
        error?.let { index to it }
    }.toMap()

    /** The season intervals, or null while a row has an error. */
    fun toSeasonIntervals(): SeasonIntervals? =
        if (rowErrors().isNotEmpty()) null else SeasonIntervals(periods.map { SeasonPeriod(it.start, if (it.rest) null else it.intervalDays!!) })

    private companion object {
        val LEAP_DAY: MonthDay = MonthDay.of(2, 29)
    }
}
