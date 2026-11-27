package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

// CA-07, CA-08: the grid of the weeks, Monday first.
class CalendarMonthTest {

    @Test
    fun `CA-08 the grid starts on the Monday of the week of the first and ends on the Sunday of the week of the last day`() {
        val weeks = CalendarMonth.weeks(YearMonth.of(2026, 11))

        assertEquals(LocalDate.of(2026, 10, 26), weeks.first().first())
        assertEquals(LocalDate.of(2026, 12, 6), weeks.last().last())
        assertEquals(6, weeks.size)
        assertEquals(setOf(7), weeks.map { it.size }.toSet())
        assertEquals(DayOfWeek.MONDAY, weeks[2].first().dayOfWeek)
    }

    @Test
    fun `CA-08 a month that begins on a Monday and has 28 days has four weeks`() {
        assertEquals(4, CalendarMonth.weeks(YearMonth.of(2027, 2)).size)
    }

    @Test
    fun `CA-08 a month of 31 days that ends on a Saturday has five weeks`() {
        assertEquals(5, CalendarMonth.weeks(YearMonth.of(2026, 10)).size)
    }
}
