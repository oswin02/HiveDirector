package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate

/** The sum of a year up to its last complete day (GD-02, GD-05). */
data class GrowingDegreeSumResult(
    val sum: Double,
    /** The last complete day, or null when there is none yet (1 January). */
    val lastDay: LocalDate?,
    val daysWithoutData: Int,
    /** The first day the sum reaches [GrowingDegreeSum.THRESHOLD] (GD-03). */
    val thresholdReachedOn: LocalDate?,
)

/** One day of the course of a year (GD-18): the daily mean, null without data, and the sum up to and including the day. */
data class CoursePoint(val date: LocalDate, val dailyMean: Double?, val sum: Double)

/** Grünland-Temperatursumme, see docs/02-features/growing-degree-sum.md. */
object GrowingDegreeSum {
    const val THRESHOLD = 200.0

    /** The weighted value of one day (GD-01). */
    fun weightedValue(date: LocalDate, dailyMean: Double): Double {
        if (dailyMean <= 0.0) return 0.0
        val weight = when (date.monthValue) {
            1 -> 0.5
            2 -> 0.75
            else -> 1.0
        }
        return dailyMean * weight
    }

    /** [dailyMeans] holds the days that have a daily mean (GD-04); [today] is never part of the sum (GD-05). */
    fun of(year: Int, dailyMeans: Map<LocalDate, Double>, today: LocalDate): GrowingDegreeSumResult {
        val first = LocalDate.of(year, 1, 1)
        val last = minOf(LocalDate.of(year, 12, 31), today.minusDays(1))
        if (last.isBefore(first)) return GrowingDegreeSumResult(0.0, null, 0, null)

        var sum = 0.0
        var without = 0
        var reached: LocalDate? = null
        var date = first
        while (!date.isAfter(last)) {
            val mean = dailyMeans[date]
            if (mean == null) {
                without++
            } else {
                sum += weightedValue(date, mean)
                if (reached == null && sum >= THRESHOLD) reached = date
            }
            date = date.plusDays(1)
        }
        return GrowingDegreeSumResult(sum, last, without, reached)
    }

    /** GD-18: the sum on every day of [year] from 1 January to [through]; empty without a last day. */
    fun course(year: Int, dailyMeans: Map<LocalDate, Double>, through: LocalDate?): List<CoursePoint> {
        if (through == null) return emptyList()
        val last = minOf(through, LocalDate.of(year, 12, 31))
        val points = mutableListOf<CoursePoint>()
        var sum = 0.0
        var date = LocalDate.of(year, 1, 1)
        while (!date.isAfter(last)) {
            val mean = dailyMeans[date]
            if (mean != null) sum += weightedValue(date, mean)
            points += CoursePoint(date, mean, sum)
            date = date.plusDays(1)
        }
        return points
    }
}
