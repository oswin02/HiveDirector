package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

/** The plants of the guide values for blooms (GD-22). */
enum class BloomPlant {
    LIVERLEAF, HAZEL, COLTSFOOT, GOAT_WILLOW, FORSYTHIA, WINTER_HEATH, ALPENROSE, BIRCH, CHERRY, APPLE_DANDELION
}

/**
 * The sum at which a plant starts to bloom. An [approximate] value is derived, not published (GD-29). A value with a
 * [minElevation] in metres counts only for stations at that elevation or higher and stays off their card (GD-30).
 */
data class BloomGuideValue(
    val plant: BloomPlant,
    val value: Double,
    val approximate: Boolean = false,
    val minElevation: Int? = null,
) {
    val onCard: Boolean get() = minElevation == null
}

/**
 * The estimated day a guide value is reached (GD-24 to GD-26): [date] from the mean of the earlier years, [earliest] and
 * [latest] from the years that differ most, and the number of [years] that counted.
 */
data class BloomEstimate(val date: LocalDate, val earliest: LocalDate, val latest: LocalDate, val years: Int) {
    /** GD-26: the range is shown only when the two dates differ. */
    val hasRange: Boolean get() = earliest != latest
}

/**
 * Guide values of the growing degree sum for blooms (GD-22, ADR 0102, ADR 0131), ascending. They come from unofficial lists and
 * are constants here so that official values replace them in one place.
 */
object BloomGuide {
    /** Alpenrose counts from this elevation in metres on (GD-30). */
    private const val MOUNTAIN = 1500

    val VALUES: List<BloomGuideValue> = listOf(
        BloomGuideValue(BloomPlant.LIVERLEAF, 50.0),
        BloomGuideValue(BloomPlant.HAZEL, 65.0),
        BloomGuideValue(BloomPlant.COLTSFOOT, 75.0),
        BloomGuideValue(BloomPlant.GOAT_WILLOW, 120.0),
        BloomGuideValue(BloomPlant.FORSYTHIA, 200.0),
        BloomGuideValue(BloomPlant.WINTER_HEATH, 200.0),
        BloomGuideValue(BloomPlant.ALPENROSE, 350.0, approximate = true, minElevation = MOUNTAIN),
        BloomGuideValue(BloomPlant.BIRCH, 400.0),
        BloomGuideValue(BloomPlant.CHERRY, 500.0),
        BloomGuideValue(BloomPlant.APPLE_DANDELION, 700.0),
    )

    /** GD-30: the guide values for a station at [elevation] metres, null when it is not known. */
    fun valuesAt(elevation: Int?): List<BloomGuideValue> =
        VALUES.filter { it.minElevation == null || (elevation != null && elevation >= it.minElevation) }

    /** For each plant the first day of [course] on which the sum is its guide value or more; null until then. */
    fun reachedOn(course: List<CoursePoint>): Map<BloomPlant, LocalDate?> =
        VALUES.associate { guide -> guide.plant to course.firstOrNull { it.sum >= guide.value }?.date }

    /**
     * GD-24, GD-25 (ADR 0109): for each guide value [current] has not reached, the day it is reached. Per earlier year in
     * [earlier] it counts the days from the first day that year's sum was as high as the last sum of [current] to the day
     * that year reached the value; the mean of those days is added to the last day of [current], at the earliest the day
     * after. A year without the tie or without the value does not count; with no year left there is no entry.
     */
    fun estimate(current: List<CoursePoint>, earlier: List<List<CoursePoint>>): Map<BloomPlant, BloomEstimate> {
        val now = current.lastOrNull() ?: return emptyMap()
        val tomorrow = now.date.plusDays(1)
        val estimates = mutableMapOf<BloomPlant, BloomEstimate>()
        for (guide in VALUES.filter { now.sum < it.value }) {
            val days = earlier.mapNotNull { year ->
                val tie = year.firstOrNull { it.sum >= now.sum } ?: return@mapNotNull null
                val reached = year.firstOrNull { it.sum >= guide.value } ?: return@mapNotNull null
                ChronoUnit.DAYS.between(tie.date, reached.date)
            }
            if (days.isEmpty()) continue
            fun at(n: Long) = maxOf(now.date.plusDays(n), tomorrow)
            estimates[guide.plant] = BloomEstimate(at(days.average().roundToLong()), at(days.min()), at(days.max()), days.size)
        }
        return estimates
    }
}
