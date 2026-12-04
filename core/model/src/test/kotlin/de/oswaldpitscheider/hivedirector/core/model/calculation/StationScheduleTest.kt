package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// RS-28, RS-29: the opening days of a mating station and the days to bring and fetch the mating nucs.
class StationScheduleTest {

    // 2027-05-20 is a Thursday: bringing is calculated on Friday 2027-06-04, fetching on Friday 2027-06-18.
    private val graft = LocalDate.of(2027, 5, 20)
    private val calculated = LocalDate.of(2027, 6, 4)
    private fun at(hour: Int) = LocalTime.of(hour, 0)
    private fun day(month: Int, day: Int) = LocalDate.of(2027, month, day)
    private fun weekly(weekday: DayOfWeek, from: Int = 8, to: Int = 12) = WeeklyOpening(weekday, at(from), at(to))
    private fun single(date: LocalDate, from: Int = 14, to: Int = 16) = OpeningDate(date, at(from), at(to))

    private fun station(
        start: LocalDate? = null,
        end: LocalDate? = null,
        openings: List<WeeklyOpening> = emptyList(),
        dates: List<OpeningDate> = emptyList(),
    ) = MatingStation(
        RecordMeta(UUID(0, 1), 1, Instant.EPOCH, UUID(0, 2), null), "Station", seasonStart = start, seasonEnd = end,
        openings = openings, openingDates = dates, meetingPoint = "Bridge", notes = "No drones",
    )

    private fun days(station: MatingStation, steps: List<RearingStepPlan> = RearingStep.table(), broughtOn: LocalDate? = null) =
        StationSchedule.days(station, graft, steps, broughtOn)

    @Test
    fun `RS-28 a station without season, weekly times and single dates gives the calculated days`() {
        assertEquals(StationDays(calculated, day(6, 18)), days(station()))
    }

    @Test
    fun `RS-28 bringing is on the first opening day on or after grafting plus its day`() {
        assertEquals(day(6, 5), days(station(openings = listOf(weekly(DayOfWeek.SATURDAY)))).bringing)
        // The calculated day itself is an opening day.
        assertEquals(calculated, days(station(openings = listOf(weekly(DayOfWeek.FRIDAY)))).bringing)
        // The earliest of several weekly times.
        assertEquals(day(6, 5), days(station(openings = listOf(weekly(DayOfWeek.WEDNESDAY), weekly(DayOfWeek.SATURDAY)))).bringing)
    }

    @Test
    fun `RS-28 fetching is on the first opening day on or after 14 days after bringing`() {
        val days = days(station(openings = listOf(weekly(DayOfWeek.SATURDAY))))

        assertEquals(day(6, 5), days.bringing)
        assertEquals(day(6, 19), days.fetching)
        assertEquals(null, days.hint)
    }

    @Test
    fun `RS-28 the days of the steps of the series count`() {
        val steps = RearingStep.table().map {
            when (it.step) {
                RearingStep.TO_STATION -> it.copy(day = 22)
                RearingStep.FROM_STATION -> it.copy(day = 21)
                else -> it
            }
        }
        val days = days(station(openings = listOf(weekly(DayOfWeek.SATURDAY))), steps)

        assertEquals(day(6, 12), days.bringing)
        assertEquals(day(7, 3), days.fetching)
    }

    @Test
    fun `RS-28 weekly times count inside the season only, its first and last day included`() {
        val saturdays = listOf(weekly(DayOfWeek.SATURDAY))

        assertEquals(day(6, 12), days(station(start = day(6, 12), openings = saturdays)).bringing)
        val ending = days(station(start = day(6, 5), end = day(6, 19), openings = saturdays))
        assertEquals(StationDays(day(6, 5), day(6, 19)), ending)
        assertEquals(StationDays(null, null, StationHint.NO_BRINGING_DAY), days(station(end = day(6, 4), openings = saturdays)))
    }

    @Test
    fun `RS-28 a single date counts also outside the season and adds to the weekly times`() {
        val outside = station(start = day(7, 1), end = day(8, 31), openings = listOf(weekly(DayOfWeek.SATURDAY)), dates = listOf(single(day(6, 8))))

        assertEquals(day(6, 8), days(outside).bringing)
        assertEquals(day(7, 3), days(outside).fetching)
        // A single date does not remove a weekly day before it.
        val both = station(openings = listOf(weekly(DayOfWeek.SATURDAY)), dates = listOf(single(day(6, 8))))
        assertEquals(day(6, 5), days(both).bringing)
    }

    @Test
    fun `RS-28 single dates alone are the only opening days`() {
        val days = days(station(dates = listOf(single(day(6, 1)), single(day(6, 10)), single(day(6, 30)))))

        assertEquals(StationDays(day(6, 10), day(6, 30)), days)
    }

    @Test
    fun `RS-28 without an opening day 14 days later the last one after bringing is taken, with a hint`() {
        val days = days(station(end = day(6, 17), openings = listOf(weekly(DayOfWeek.SATURDAY))))

        assertEquals(StationDays(day(6, 5), day(6, 12), StationHint.FETCHING_EARLY), days)
    }

    @Test
    fun `RS-28 the last one of single dates and weekly times together`() {
        val days = days(station(end = day(6, 12), openings = listOf(weekly(DayOfWeek.SATURDAY)), dates = listOf(single(day(6, 15)), single(day(5, 1)))))

        assertEquals(StationDays(day(6, 5), day(6, 15), StationHint.FETCHING_EARLY), days)
    }

    @Test
    fun `RS-29 no day after bringing leaves no day for fetching`() {
        val days = days(station(dates = listOf(single(day(6, 10)))))

        assertEquals(StationDays(day(6, 10), null, StationHint.NO_FETCHING_DAY), days)
    }

    @Test
    fun `RS-29 without opening data after bringing no day is left for bringing`() {
        assertEquals(StationDays(null, null, StationHint.NO_BRINGING_DAY), days(station(dates = listOf(single(day(6, 3))))))
        // A season alone names no opening day.
        assertEquals(StationDays(null, null, StationHint.NO_BRINGING_DAY), days(station(start = day(5, 1), end = day(8, 31))))
    }

    @Test
    fun `RS-28 fetching comes after bringing, whatever its day`() {
        val steps = RearingStep.table().map { if (it.step == RearingStep.FROM_STATION) it.copy(day = -3) else it }
        val days = days(station(openings = listOf(weekly(DayOfWeek.SATURDAY))), steps)

        assertEquals(day(6, 12), days.fetching)
    }

    @Test
    fun `RS-28 once the nucs are brought fetching counts from that day`() {
        val days = days(station(openings = listOf(weekly(DayOfWeek.SATURDAY))), broughtOn = day(6, 12))

        assertEquals(StationDays(day(6, 12), day(6, 26)), days)
    }

    @Test
    fun `RS-28 the opening times of a day are its weekly times in the season and its single dates`() {
        val station = station(
            end = day(6, 30), openings = listOf(weekly(DayOfWeek.SATURDAY, 15, 17), weekly(DayOfWeek.SATURDAY, 8, 12), weekly(DayOfWeek.SUNDAY)),
            dates = listOf(single(day(6, 5), 13, 14), single(day(7, 3), 9, 10)),
        )

        assertEquals(listOf(OpeningHours(at(8), at(12)), OpeningHours(at(13), at(14)), OpeningHours(at(15), at(17))), StationSchedule.hoursOn(station, day(6, 5)))
        assertEquals(listOf(OpeningHours(at(9), at(10))), StationSchedule.hoursOn(station, day(7, 3)))
        assertEquals(emptyList<OpeningHours>(), StationSchedule.hoursOn(station, day(7, 10)))
        assertEquals(StationVisit(listOf(OpeningHours(at(9), at(10))), "Bridge", "No drones"), StationSchedule.visit(station, day(7, 3)))
    }
}
