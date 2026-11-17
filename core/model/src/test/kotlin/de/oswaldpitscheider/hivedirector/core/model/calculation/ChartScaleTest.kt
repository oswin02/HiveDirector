package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// EV-09: the axis of a chart drawn by the app.
class ChartScaleTest {

    @Test
    fun `EV-09 the axis ends at a round number above the largest value, in equal steps from 0`() {
        assertEquals(listOf(0L, 5L, 10L, 15L, 20L), ChartScale.ticks(17))
        assertEquals(listOf(0L, 25L, 50L, 75L, 100L), ChartScale.ticks(100))
        assertEquals(listOf(0L, 500L, 1_000L, 1_500L, 2_000L), ChartScale.ticks(1_240))
        assertEquals(listOf(0L, 2L, 4L, 6L, 8L), ChartScale.ticks(7))
    }

    @Test
    fun `EV-09 without values or with zeros the axis still has a usable range`() {
        assertEquals(listOf(0L, 1L, 2L, 3L, 4L), ChartScale.ticks(0))
        assertEquals(listOf(0L, 1L, 2L, 3L, 4L), ChartScale.ticks(-5))
    }

    @Test
    fun `EV-09 a value is placed as a fraction of the axis`() {
        assertEquals(0.5f, ChartScale.fraction(10, ChartScale.ticks(17)), 0.0001f)
        assertEquals(0f, ChartScale.fraction(-3, ChartScale.ticks(17)), 0.0001f)
        assertEquals(1f, ChartScale.fraction(99, ChartScale.ticks(17)), 0.0001f)
    }
}
