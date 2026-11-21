package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.time.LocalDate
import java.time.MonthDay

/** A season starting on [start] with its default inspection interval (ADR 0016), or a winter rest when [intervalDays] is null (RM-41). */
data class SeasonPeriod(val start: MonthDay, val intervalDays: Int?) {
    init {
        require(start != LEAP_DAY) { "29 February is not allowed as a season start" }
        require(intervalDays == null || intervalDays in INTERVAL_DAYS) { "Season interval must be in $INTERVAL_DAYS days, was $intervalDays" }
    }

    /** RM-41: no inspection is due in this period. */
    val rest: Boolean get() = intervalDays == null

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
        require(periods.any { !it.rest }) { "At least one season period needs days" }
    }

    /** The default interval in days that applies on [date]; in a winter rest that of the first period after it (RM-03, RM-41). */
    fun intervalOn(date: LocalDate): Int = checkNotNull(periodOn(firstActiveOnOrAfter(date)).intervalDays)

    /** RM-41: the last day of the winter rest that [date] lies in, or null outside a winter rest. */
    fun restEndOn(date: LocalDate): LocalDate? = if (periodOn(date).rest) firstActiveOnOrAfter(date).minusDays(1) else null

    private fun periodOn(date: LocalDate): SeasonPeriod {
        val day = MonthDay.from(date)
        return periods.lastOrNull { it.start <= day } ?: periods.last()
    }

    /** [date] itself outside a rest, else the start of the first period with days after it. */
    private fun firstActiveOnOrAfter(date: LocalDate): LocalDate {
        var day = date
        while (periodOn(day).rest) day = nextStartAfter(day)
        return day
    }

    private fun nextStartAfter(date: LocalDate): LocalDate {
        val day = MonthDay.from(date)
        return periods.firstOrNull { it.start > day }?.start?.atYear(date.year) ?: periods.first().start.atYear(date.year + 1)
    }

    override fun equals(other: Any?): Boolean = other is SeasonIntervals && other.periods == periods

    override fun hashCode(): Int = periods.hashCode()

    override fun toString(): String = "SeasonIntervals($periods)"

    companion object {
        const val MAX_PERIODS = 12

        /** 14 days in March, 7 days from April to July, 14 days from August to October, winter rest from November (RM-41). */
        val DEFAULT = SeasonIntervals(
            listOf(
                SeasonPeriod(MonthDay.of(3, 1), 14),
                SeasonPeriod(MonthDay.of(4, 1), 7),
                SeasonPeriod(MonthDay.of(8, 1), 14),
                SeasonPeriod(MonthDay.of(11, 1), null),
            ),
        )
    }
}
