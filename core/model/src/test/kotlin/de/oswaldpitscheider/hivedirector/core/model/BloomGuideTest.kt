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
    fun `GD-22 the guide values run from liverleaf 50 to apple and dandelion 700`() {
        assertEquals(
            listOf(
                BloomPlant.LIVERLEAF to 50.0,
                BloomPlant.HAZEL to 65.0,
                BloomPlant.COLTSFOOT to 75.0,
                BloomPlant.GOAT_WILLOW to 120.0,
                BloomPlant.FORSYTHIA to 200.0,
                BloomPlant.WINTER_HEATH to 200.0,
                BloomPlant.ALPENROSE to 350.0,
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

        assertEquals(LocalDate.of(2026, 1, 10), reached[BloomPlant.LIVERLEAF]) // 10 x 5 = 50
        assertEquals(LocalDate.of(2026, 1, 13), reached[BloomPlant.HAZEL])
        assertEquals(LocalDate.of(2026, 1, 15), reached[BloomPlant.COLTSFOOT])
        assertEquals(LocalDate.of(2026, 1, 24), reached[BloomPlant.GOAT_WILLOW])
        assertEquals(LocalDate.of(2026, 2, 6), reached[BloomPlant.FORSYTHIA]) // 155 + 6 x 7.5 = 200
        assertEquals(LocalDate.of(2026, 2, 6), reached[BloomPlant.WINTER_HEATH])
        assertEquals(LocalDate.of(2026, 3, 4), reached[BloomPlant.BIRCH])
        assertEquals(LocalDate.of(2026, 3, 14), reached[BloomPlant.CHERRY])
        assertEquals(LocalDate.of(2026, 4, 3), reached[BloomPlant.APPLE_DANDELION])
    }

    @Test
    fun `GD-22 a value not yet reached has no day`() {
        // 0.3 degrees up to 9 June: 41.25, below the lowest value.
        val reached = BloomGuide.reachedOn(course(0.3, LocalDate.of(2026, 6, 9)))

        BloomPlant.entries.forEach { assertEquals(null, reached[it]) }
    }

    @Test
    fun `GD-29 only the value of Alpenrose is approximate`() {
        assertEquals(listOf(BloomPlant.ALPENROSE), BloomGuide.VALUES.filter { it.approximate }.map { it.plant })
    }

    @Test
    fun `GD-30 Alpenrose counts from 1500 m on`() {
        fun plants(elevation: Int?) = BloomGuide.valuesAt(elevation).map { it.plant }

        assertEquals(BloomPlant.entries, plants(1500))
        assertEquals(BloomPlant.entries, plants(2040))
        assertEquals(BloomPlant.entries - BloomPlant.ALPENROSE, plants(1499))
    }

    @Test
    fun `GD-30 without a known elevation there is no Alpenrose`() {
        assertEquals(BloomPlant.entries - BloomPlant.ALPENROSE, BloomGuide.valuesAt(null).map { it.plant })
    }

    @Test
    fun `GD-30 Alpenrose is the only value that is not for the card`() {
        assertEquals(listOf(BloomPlant.ALPENROSE), BloomGuide.VALUES.filterNot { it.onCard }.map { it.plant })
    }

    @Test
    fun `GD-22 an empty course reaches nothing`() {
        BloomGuide.reachedOn(emptyList()).values.forEach { assertEquals(null, it) }
    }
}
