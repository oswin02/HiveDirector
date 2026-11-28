package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

// Rules from docs/02-features/growing-degree-sum.md, GD-01 to GD-05.
class GrowingDegreeSumTest {

    private fun day(month: Int, dayOfMonth: Int) = LocalDate.of(2026, month, dayOfMonth)

    private fun sumOf(
        means: Map<LocalDate, Double>,
        today: LocalDate = day(12, 31),
    ) = GrowingDegreeSum.of(2026, means, today)

    @Test
    fun `GD-01 January counts half, February three quarters, March to December in full`() {
        assertEquals(5.0, GrowingDegreeSum.weightedValue(day(1, 10), 10.0), 1e-9)
        assertEquals(7.5, GrowingDegreeSum.weightedValue(day(2, 10), 10.0), 1e-9)
        assertEquals(10.0, GrowingDegreeSum.weightedValue(day(3, 1), 10.0), 1e-9)
        assertEquals(10.0, GrowingDegreeSum.weightedValue(day(12, 31), 10.0), 1e-9)
    }

    @Test
    fun `GD-01 a daily mean of zero or below gives zero`() {
        assertEquals(0.0, GrowingDegreeSum.weightedValue(day(4, 1), 0.0), 1e-9)
        assertEquals(0.0, GrowingDegreeSum.weightedValue(day(4, 1), -3.5), 1e-9)
    }

    @Test
    fun `GD-02 the sum adds the weighted values from 1 January to yesterday`() {
        val result = sumOf(
            mapOf(day(1, 1) to 4.0, day(2, 1) to 8.0, day(3, 1) to 5.0, day(3, 2) to -2.0),
            today = day(3, 3),
        )

        assertEquals(2.0 + 6.0 + 5.0, result.sum, 1e-9)
        assertEquals(day(3, 2), result.lastDay)
    }

    @Test
    fun `GD-02 days without a daily mean add nothing and are counted`() {
        val result = sumOf(mapOf(day(3, 1) to 5.0), today = day(3, 4))

        // 1 January to 3 March are 31 + 28 + 3 = 62 days, one of them with data
        assertEquals(5.0, result.sum, 1e-9)
        assertEquals(61, result.daysWithoutData)
    }

    @Test
    fun `GD-03 the threshold date is the first day the sum reaches 200`() {
        val means = (0 until 40).associate { day(4, 1).plusDays(it.toLong()) to 10.0 }

        val result = sumOf(means)

        // March has 31 days without data; 20 days of 10 reach 200 on 20 April
        assertEquals(day(4, 20), result.thresholdReachedOn)
    }

    @Test
    fun `GD-03 there is no threshold date below 200`() {
        val result = sumOf(mapOf(day(4, 1) to 10.0), today = day(4, 2))

        assertNull(result.thresholdReachedOn)
    }

    @Test
    fun `GD-05 today is never part of the sum`() {
        val result = sumOf(mapOf(day(5, 1) to 10.0, day(5, 2) to 10.0), today = day(5, 2))

        assertEquals(10.0, result.sum, 1e-9)
        assertEquals(day(5, 1), result.lastDay)
    }

    @Test
    fun `GD-05 a year that is over runs to 31 December`() {
        val result = GrowingDegreeSum.of(2025, mapOf(LocalDate.of(2025, 12, 31) to 6.0), day(1, 5))

        assertEquals(6.0, result.sum, 1e-9)
        assertEquals(LocalDate.of(2025, 12, 31), result.lastDay)
    }

    @Test
    fun `GD-05 on 1 January there is no complete day yet`() {
        val result = GrowingDegreeSum.of(2026, emptyMap(), day(1, 1))

        assertEquals(0.0, result.sum, 1e-9)
        assertNull(result.lastDay)
        assertEquals(0, result.daysWithoutData)
    }

    // GD-04: the daily mean of a day

    private fun measurements(count: Int, value: Double, from: Instant) =
        (0 until count).map { Measurement(from.plusSeconds(600L * it), value) }

    @Test
    fun `GD-04 the daily mean is the mean of all measurements of the day in Rome time`() {
        val start = Instant.parse("2026-04-10T22:00:00Z") // 11 April 00:00 in Rome (UTC+2)
        val data = measurements(144, 8.0, start) + measurements(10, 30.0, start.minusSeconds(6000))

        val means = DailyMeans.of(data, 600)

        assertEquals(setOf(day(4, 11)), means.keys)
        assertEquals(8.0, means.getValue(day(4, 11)), 1e-9)
    }

    @Test
    fun `GD-04 a day with fewer than 75 percent of the measurements has no daily mean`() {
        val start = Instant.parse("2026-04-10T22:00:00Z")

        val enough = DailyMeans.of(measurements(108, 8.0, start), 600)
        val tooFew = DailyMeans.of(measurements(107, 8.0, start), 600)

        assertEquals(8.0, enough.getValue(day(4, 11)), 1e-9)
        assertNull(tooFew[day(4, 11)])
    }

    @Test
    fun `GD-04 hourly and daily measurements need 75 percent of what is expected`() {
        val start = Instant.parse("2026-04-10T22:00:00Z")
        val hourly = (0 until 18).map { Measurement(start.plusSeconds(3600L * it), 6.0) }
        val daily = listOf(Measurement(start.plusSeconds(43200), 4.0))

        assertEquals(6.0, DailyMeans.of(hourly, 3600).getValue(day(4, 11)), 1e-9)
        assertEquals(4.0, DailyMeans.of(daily, 86400).getValue(day(4, 11)), 1e-9)
    }
}

// GD-18: the course of the sum over the year.
class GrowingDegreeSumCourseTest {
    private fun day(month: Int, dayOfMonth: Int) = LocalDate.of(2026, month, dayOfMonth)

    @Test
    fun `GD-18 the course has the sum on every day up to the last one, with its daily mean`() {
        val means = mapOf(day(3, 1) to 10.0, day(3, 2) to 5.0, day(3, 4) to 2.0)
        val course = GrowingDegreeSum.course(2026, means, through = day(3, 4))
        // 1 January to 4 March: 63 days.
        assertEquals(63, course.size)
        val first = course.first { it.date == day(3, 1) }
        assertEquals(10.0, first.sum, 1e-9)
        assertEquals(10.0, first.dailyMean!!, 1e-9)
        val gap = course.first { it.date == day(3, 3) }
        assertEquals(15.0, gap.sum, 1e-9)
        assertNull(gap.dailyMean)
        assertEquals(17.0, course.last().sum, 1e-9)
        assertEquals(day(3, 4), course.last().date)
    }

    @Test
    fun `GD-18 a year without a last day has an empty course`() {
        assertEquals(0, GrowingDegreeSum.course(2026, emptyMap(), through = null).size)
    }
}
