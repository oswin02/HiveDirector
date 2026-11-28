package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate

/** The plants of the guide values for blooms (GD-22). */
enum class BloomPlant { FORSYTHIA, BIRCH, CHERRY, APPLE_DANDELION }

data class BloomGuideValue(val plant: BloomPlant, val value: Double)

/**
 * Guide values of the growing degree sum for blooms (GD-22, ADR 0102). They come from an unofficial list and are
 * constants here so that official values replace them in one place.
 */
object BloomGuide {
    val VALUES: List<BloomGuideValue> = listOf(
        BloomGuideValue(BloomPlant.FORSYTHIA, 200.0),
        BloomGuideValue(BloomPlant.BIRCH, 400.0),
        BloomGuideValue(BloomPlant.CHERRY, 500.0),
        BloomGuideValue(BloomPlant.APPLE_DANDELION, 700.0),
    )

    /** For each plant the first day of [course] on which the sum is its guide value or more; null until then. */
    fun reachedOn(course: List<CoursePoint>): Map<BloomPlant, LocalDate?> =
        VALUES.associate { guide -> guide.plant to course.firstOrNull { it.sum >= guide.value }?.date }
}
