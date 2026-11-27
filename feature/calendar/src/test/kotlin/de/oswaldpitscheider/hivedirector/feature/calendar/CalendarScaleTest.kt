package de.oswaldpitscheider.hivedirector.feature.calendar

import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarDays
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarMonth
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyApiaries
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItems
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.testing.ReferenceData
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.calendarEvent
import de.oswaldpitscheider.hivedirector.core.testing.fastestMillis
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.YearMonth

/** CA-15 with the reference data of a large operation and 500 events, many of them over several days. */
class CalendarScaleTest {
    private val data = ReferenceData()
    private val events = (1..500).map { n ->
        calendarEvent("Termin $n", TODAY.plusDays(n % 200L - 20).toString(), end = TODAY.plusDays(n % 200L - 20 + n % 15).toString())
    }
    private val apiaryOf = ColonyApiaries.of(data.placements, data.hives)
    private val names = CalendarNames(data.colonies.associate { it.meta.id to checkNotNull(it.name) }, data.apiaries.associate { it.meta.id to it.name })

    private fun due() = DueItems.list(data.colonies, data.placements, data.inspections, data.treatments, data.tasks, SeasonIntervals.DEFAULT, TODAY)

    @Test
    fun `CA-15 a month is built in less than 300 ms with the reference data`() {
        val weeks = CalendarMonth.weeks(YearMonth.from(TODAY))
        val range = weeks.first().first()..weeks.last().last()

        val millis = fastestMillis {
            val entries = CalendarDays.entries(range, events, due(), apiaryOf, TODAY)
            entries.forEach { (day, list) -> list.forEach { CalendarRows.of(it, day, names) } }
        }

        assertTrue(millis < 300, "$millis ms")
    }

    @Test
    fun `CA-15 the agenda is built in less than 300 ms with the reference data`() {
        val millis = fastestMillis {
            val entries = CalendarDays.entries(CalendarDays.agendaRange(TODAY), events, due(), apiaryOf, TODAY)
            entries.forEach { (day, list) -> list.forEach { CalendarRows.of(it, day, names) } }
        }

        assertTrue(millis < 300, "$millis ms")
    }
}
