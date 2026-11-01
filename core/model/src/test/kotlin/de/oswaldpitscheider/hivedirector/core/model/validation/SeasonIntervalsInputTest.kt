package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonPeriod
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.MonthDay

class SeasonIntervalsInputTest {

    private fun input(vararg periods: Pair<MonthDay, Int?>) = SeasonIntervalsInput(periods.map { (start, days) -> SeasonPeriodInput(start, days) })

    @Test
    fun `RM-03 edited periods become the season intervals`() {
        val input = input(MonthDay.of(3, 15) to 10, MonthDay.of(9, 1) to 21)

        assertEquals(emptyMap<Int, ValidationError>(), input.rowErrors())
        assertEquals(
            SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(3, 15), 10), SeasonPeriod(MonthDay.of(9, 1), 21))),
            input.toSeasonIntervals(),
        )
    }

    @Test
    fun `RM-03 days outside 1 to 60 or missing are shown at their row`() {
        val input = input(MonthDay.of(4, 1) to 0, MonthDay.of(6, 1) to 7, MonthDay.of(8, 1) to null, MonthDay.of(10, 1) to 61)

        assertEquals(
            mapOf(
                0 to ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE,
                2 to ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE,
                3 to ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE,
            ),
            input.rowErrors(),
        )
        assertNull(input.toSeasonIntervals())
    }

    @Test
    fun `RM-03 two periods cannot start on the same day, and 29 February is not a start`() {
        val input = input(MonthDay.of(4, 1) to 7, MonthDay.of(2, 29) to 7, MonthDay.of(4, 1) to 14)

        assertEquals(
            mapOf(1 to ValidationError.SEASON_START_INVALID, 2 to ValidationError.SEASON_START_TAKEN),
            input.rowErrors(),
        )
    }
}
