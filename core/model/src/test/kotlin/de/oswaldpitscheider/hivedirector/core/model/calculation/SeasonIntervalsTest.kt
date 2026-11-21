package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate
import java.time.MonthDay

class SeasonIntervalsTest {

    @ParameterizedTest
    @CsvSource(
        "2026-03-31, 14",
        "2026-04-01, 7",
        "2026-07-31, 7",
        "2026-08-01, 14",
        "2026-12-31, 14",
        "2027-01-01, 14",
    )
    fun `RM-03 RM-41 the default is 7 days from April to July and 14 days otherwise, in the winter rest those of March`(date: LocalDate, days: Int) {
        assertEquals(days, SeasonIntervals.DEFAULT.intervalOn(date))
    }

    @Test
    fun `RM-03 periods and days are not hard-coded`() {
        val seasons = SeasonIntervals(
            listOf(
                SeasonPeriod(MonthDay.of(11, 1), 30),
                SeasonPeriod(MonthDay.of(3, 15), 10),
                SeasonPeriod(MonthDay.of(5, 1), 5),
            ),
        )

        assertEquals(30, seasons.intervalOn(LocalDate.of(2026, 3, 14)))
        assertEquals(10, seasons.intervalOn(LocalDate.of(2026, 3, 15)))
        assertEquals(5, seasons.intervalOn(LocalDate.of(2026, 10, 31)))
        assertEquals(30, seasons.intervalOn(LocalDate.of(2026, 11, 1)))
    }

    @Test
    fun `RM-03 a single period applies all year`() {
        val seasons = SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(6, 1), 9)))

        assertEquals(9, seasons.intervalOn(LocalDate.of(2026, 1, 1)))
        assertEquals(9, seasons.intervalOn(LocalDate.of(2026, 6, 1)))
    }

    @Test
    fun `RM-03 leap day falls into the period before 1 March`() {
        val seasons = SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(3, 1), 7), SeasonPeriod(MonthDay.of(2, 1), 20)))

        assertEquals(20, seasons.intervalOn(LocalDate.of(2028, 2, 29)))
    }

    @Test
    fun `RM-03 invalid season settings are rejected`() {
        assertThrows<IllegalArgumentException> { SeasonIntervals(emptyList()) }
        assertThrows<IllegalArgumentException> {
            SeasonIntervals((1..13).map { SeasonPeriod(MonthDay.of(1, it), 7) })
        }
        assertThrows<IllegalArgumentException> {
            SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(4, 1), 7), SeasonPeriod(MonthDay.of(4, 1), 14)))
        }
        assertThrows<IllegalArgumentException> { SeasonPeriod(MonthDay.of(2, 29), 7) }
        assertThrows<IllegalArgumentException> { SeasonPeriod(MonthDay.of(4, 1), 0) }
        assertThrows<IllegalArgumentException> { SeasonPeriod(MonthDay.of(4, 1), 61) }
    }

    @Test
    fun `RM-41 the default has a winter rest from 1 November to the end of February`() {
        val seasons = SeasonIntervals.DEFAULT

        assertEquals(LocalDate.of(2027, 2, 28), seasons.restEndOn(LocalDate.of(2026, 11, 1)))
        assertEquals(LocalDate.of(2027, 2, 28), seasons.restEndOn(LocalDate.of(2027, 1, 15)))
        assertEquals(LocalDate.of(2028, 2, 29), seasons.restEndOn(LocalDate.of(2028, 2, 29)))
        assertEquals(null, seasons.restEndOn(LocalDate.of(2026, 10, 31)))
        assertEquals(null, seasons.restEndOn(LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun `RM-41 RM-03 periods of rest next to each other are one rest, and in it the interval after it applies`() {
        val seasons = SeasonIntervals(
            listOf(SeasonPeriod(MonthDay.of(11, 1), null), SeasonPeriod(MonthDay.of(1, 1), null), SeasonPeriod(MonthDay.of(4, 1), 10)),
        )

        assertEquals(LocalDate.of(2027, 3, 31), seasons.restEndOn(LocalDate.of(2026, 11, 15)))
        assertEquals(10, seasons.intervalOn(LocalDate.of(2026, 12, 10)))
    }

    @Test
    fun `RM-41 at least one period has days`() {
        assertThrows<IllegalArgumentException> { SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(11, 1), null))) }
    }
}
