package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.time.LocalDate
import java.time.MonthDay

/** A season starting on [start] with its default inspection interval (ADR 0016). */
data class SeasonPeriod(val start: MonthDay, val intervalDays: Int) {
    init {
        require(start != LEAP_DAY) { "29 February is not allowed as a season start" }
        require(intervalDays in INTERVAL_DAYS) { "Season interval must be in $INTERVAL_DAYS days, was $intervalDays" }
    }

    companion object {
        /** Same range as a colony's own interval (HM-22). */
        val INTERVAL_DAYS = 1..60
        private val LEAP_DAY = MonthDay.of(2, 29)
    }
}

/**
 * Season default inspection intervals (RM-03, ADR 0016). Each period applies from its start day until
 * the day before the next one; the last period runs over the year end. Gaps and overlaps cannot occur.
 */
class SeasonIntervals(periods: List<SeasonPeriod>) {
    val periods: List<SeasonPeriod> = periods.sortedBy { it.start }

    init {
        require(periods.size in 1..MAX_PERIODS) { "Expected 1 to $MAX_PERIODS season periods, was ${periods.size}" }
        require(periods.map { it.start }.toSet().size == periods.size) { "Season start days must be different" }
    }

    /** The default interval in days that applies on [date]. */
    fun intervalOn(date: LocalDate): Int {
        val day = MonthDay.from(date)
        return (periods.lastOrNull { it.start <= day } ?: periods.last()).intervalDays
    }

    override fun equals(other: Any?): Boolean = other is SeasonIntervals && other.periods == periods

    override fun hashCode(): Int = periods.hashCode()

    override fun toString(): String = "SeasonIntervals($periods)"

    companion object {
        const val MAX_PERIODS = 12

        /** 7 days from April to July, 14 days otherwise. */
        val DEFAULT = SeasonIntervals(
            listOf(
                SeasonPeriod(MonthDay.of(4, 1), 7),
                SeasonPeriod(MonthDay.of(8, 1), 14),
            ),
        )
    }
}
