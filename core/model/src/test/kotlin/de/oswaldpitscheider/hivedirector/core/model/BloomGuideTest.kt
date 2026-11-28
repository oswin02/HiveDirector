package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

// Rules from docs/02-features/growing-degree-sum.md, GD-22.
class BloomGuideTest {

    private fun course(celsius: Double, through: LocalDate): List<CoursePoint> {
        val means = generateSequence(LocalDate.of(2026, 1, 1)) { it.plusDays(1) }
            .takeWhile { !it.isAfter(through) }
            .associateWith { celsius }
        return GrowingDegreeSum.course(2026, means, through)
    }

    @Test
    fun `GD-22 the guide values are forsythia 200, birch 400, cherry 500, apple and dandelion 700`() {
        assertEquals(
            listOf(
                BloomPlant.FORSYTHIA to 200.0,
                BloomPlant.BIRCH to 400.0,
                BloomPlant.CHERRY to 500.0,
                BloomPlant.APPLE_DANDELION to 700.0,
            ),
            BloomGuide.VALUES.map { it.plant to it.value },
        )
    }

    @Test
    fun `GD-22 each value is reached on the first day the sum is that value or more`() {
        // 10 degrees: January 155, February 210 (365 on 28 February), then 10 a day.
        val reached = BloomGuide.reachedOn(course(10.0, LocalDate.of(2026, 6, 9)))

        assertEquals(LocalDate.of(2026, 2, 6), reached[BloomPlant.FORSYTHIA]) // 155 + 6 x 7.5 = 200
        assertEquals(LocalDate.of(2026, 3, 4), reached[BloomPlant.BIRCH])
        assertEquals(LocalDate.of(2026, 3, 14), reached[BloomPlant.CHERRY])
        assertEquals(LocalDate.of(2026, 4, 3), reached[BloomPlant.APPLE_DANDELION])
    }

    @Test
    fun `GD-22 a value not yet reached has no day`() {
        // 1 degree up to 9 June: 137.5.
        val reached = BloomGuide.reachedOn(course(1.0, LocalDate.of(2026, 6, 9)))

        BloomPlant.entries.forEach { assertEquals(null, reached[it]) }
    }

    @Test
    fun `GD-22 an empty course reaches nothing`() {
        BloomGuide.reachedOn(emptyList()).values.forEach { assertEquals(null, it) }
    }
}
