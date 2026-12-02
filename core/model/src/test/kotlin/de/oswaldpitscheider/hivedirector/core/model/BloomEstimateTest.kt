package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

// Rules from docs/02-features/growing-degree-sum.md, GD-24 to GD-26.
class BloomEstimateTest {

    /** The course of [year] from 1 January with the sum rising by [perDay] a day, for [days] days. */
    private fun course(year: Int, perDay: Double, days: Int): List<CoursePoint> =
        (0 until days).map { CoursePoint(LocalDate.of(year, 1, 1).plusDays(it.toLong()), perDay, perDay * (it + 1)) }

    // 30 days at 3 a day: the sum is 90 as of 30 January.
    private val current = course(2026, 3.0, 30)
    private val asOf = LocalDate.of(2026, 1, 30)

    @Test
    fun `GD-24 one earlier year gives the days from the tie to the guide value counted from the last complete day`() {
        // 2025 at 5 a day: 90 on 18 January (the tie), 200 on 9 February: 22 days.
        val estimate = BloomGuide.estimate(current, listOf(course(2025, 5.0, 365)))[BloomPlant.FORSYTHIA]!!

        assertEquals(asOf.plusDays(22), estimate.date)
        assertEquals(estimate.date, estimate.earliest)
        assertEquals(estimate.date, estimate.latest)
        assertEquals(1, estimate.years)
    }

    @Test
    fun `GD-24 several years give the mean of the days rounded to whole days`() {
        // 2024 (leap year) at 10 a day: 90 on 9 January, 200 on 20 January: 11 days. 2025: 22 days. Mean 16.5, rounded 17.
        val estimate = BloomGuide.estimate(current, listOf(course(2025, 5.0, 365), course(2024, 10.0, 366)))[BloomPlant.FORSYTHIA]!!

        assertEquals(asOf.plusDays(17), estimate.date)
        assertEquals(2, estimate.years)
    }

    @Test
    fun `GD-26 the range runs from the earliest to the latest date of the years`() {
        val estimate = BloomGuide.estimate(current, listOf(course(2025, 5.0, 365), course(2024, 10.0, 366)))[BloomPlant.FORSYTHIA]!!

        assertEquals(asOf.plusDays(11), estimate.earliest)
        assertEquals(asOf.plusDays(22), estimate.latest)
    }

    @Test
    fun `GD-25 a year that never reached the guide value does not count`() {
        // 2025 at 0.4 a day reaches only 146 in 365 days; 2024 reaches 200.
        val estimate = BloomGuide.estimate(current, listOf(course(2025, 0.4, 365), course(2024, 10.0, 366)))[BloomPlant.FORSYTHIA]!!

        assertEquals(1, estimate.years)
        assertEquals(asOf.plusDays(11), estimate.date)
    }

    @Test
    fun `GD-25 a year whose days are held only up to a lower sum than today has no tie and does not count`() {
        // 2025 at 1 a day, held for 60 days only: the sum stays at 60 and never gets to 90.
        val estimate = BloomGuide.estimate(current, listOf(course(2025, 1.0, 60)))

        assertTrue(estimate.isEmpty())
    }

    @Test
    fun `GD-25 without earlier years or without this year's days there is no estimate`() {
        assertTrue(BloomGuide.estimate(current, emptyList()).isEmpty())
        assertTrue(BloomGuide.estimate(emptyList(), listOf(course(2025, 5.0, 365))).isEmpty())
    }

    @Test
    fun `GD-24 only guide values this year has not reached get an estimate`() {
        // 150 days at 3 a day: 450 as of 30 May; forsythia and birch are reached.
        val estimate = BloomGuide.estimate(course(2026, 3.0, 150), listOf(course(2025, 5.0, 365)))

        assertNull(estimate[BloomPlant.FORSYTHIA])
        assertNull(estimate[BloomPlant.BIRCH])
        assertEquals(setOf(BloomPlant.CHERRY, BloomPlant.APPLE_DANDELION), estimate.keys)
    }

    @Test
    fun `GD-24 the estimate is at the earliest the day after the last complete day`() {
        // 2025 jumps from 10 to 300 on 5 January: the tie and the guide value fall on the same day, 0 days.
        val jump = listOf(10.0, 10.0, 10.0, 10.0, 300.0, 300.0).mapIndexed { i, sum ->
            CoursePoint(LocalDate.of(2025, 1, 1).plusDays(i.toLong()), null, sum)
        }
        val estimate = BloomGuide.estimate(current, listOf(jump))[BloomPlant.FORSYTHIA]!!

        assertEquals(asOf.plusDays(1), estimate.date)
    }
}
