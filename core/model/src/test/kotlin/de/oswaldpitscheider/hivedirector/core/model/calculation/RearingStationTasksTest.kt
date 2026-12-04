package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// RS-06, RS-07, RS-27 to RS-29: the tasks of a series with a mating station.
class RearingStationTasksTest {

    // Thursday; calculated: bringing Friday 06-04, fetching Friday 06-18, eggs 06-17.
    private val graft = LocalDate.of(2027, 5, 20)
    private val january = LocalDate.of(2027, 1, 1)
    private var next = 100L
    private fun meta() = RecordMeta(UUID(0, next++), 1, Instant.EPOCH, UUID(0, 2), null)
    private fun day(month: Int, day: Int) = LocalDate.of(2027, month, day)

    private fun station(vararg weekdays: DayOfWeek, end: LocalDate? = null, meetingPoint: String? = "Bridge") = MatingStation(
        meta(), "Station", seasonEnd = end, openings = weekdays.map { WeeklyOpening(it, LocalTime.of(8, 0), LocalTime.of(12, 0)) }, meetingPoint = meetingPoint,
    )

    private val saturdays = station(DayOfWeek.SATURDAY)
    private val stationSteps = RearingStep.table().map { if (it.step.atStation) it.copy(on = true) else it }
    private val plain = RearingSeries(meta(), "2027-1", graft)

    private fun at(station: MatingStation, series: RearingSeries = plain.copy(steps = stationSteps)) =
        SeriesAtStation(series.copy(matingStationId = station.meta.id), station)

    private val without = SeriesAtStation(plain, null)

    private val texts = RearingTaskTexts { step, name, visit -> RearingTaskText("${step.code} $name", "notes ${visit?.hours?.size} ${visit?.meetingPoint}") }

    /** The tasks a new series gets, as saved. */
    private fun tasksOf(state: SeriesAtStation, today: LocalDate = january) = RearingSchedule.planned(state.series, today, state.station)
        .map { Task(meta(), it.colonyId, it.date, it.step.code, "old", rearingSeriesId = state.series.meta.id, rearingStep = it.step) }

    private fun changes(before: SeriesAtStation, after: SeriesAtStation, tasks: List<Task> = tasksOf(before), today: LocalDate = january) =
        RearingSchedule.changes(before, after, tasks, today, texts)

    private fun List<Task>.of(step: RearingStep) = single { it.rearingStep == step }

    private fun TaskChanges.dates() = updated.filter { it.rearingStep in AT_STATION }.associate { it.rearingStep to it.dueDate }

    @Test
    fun `RS-28 RS-27 a series with a station gets its tasks on opening days, eggs on the day of fetching`() {
        val state = at(saturdays)

        val planned = RearingSchedule.planned(state.series, january, state.station).filter { it.step in AT_STATION }

        assertEquals(listOf(day(6, 5), day(6, 19), day(6, 19)), planned.map { it.date })
        assertEquals(listOf(StationSchedule.visit(saturdays, day(6, 5)), StationSchedule.visit(saturdays, day(6, 19)), null), planned.map { it.visit })
    }

    @Test
    fun `RS-29 a step without a day gets no task, eggs none without a day of fetching`() {
        val onlyBringing = station(DayOfWeek.SATURDAY, end = day(6, 6))
        val none = station(DayOfWeek.SATURDAY, end = day(6, 1))

        fun steps(station: MatingStation) = at(station).let { RearingSchedule.planned(it.series, january, it.station) }.map { it.step }.filter { it in AT_STATION }

        assertEquals(listOf(RearingStep.TO_STATION), steps(onlyBringing))
        assertEquals(emptyList<RearingStep>(), steps(none))
    }

    @Test
    fun `RS-27 eggs stay on the day of fetching while the fetching step is switched off, and off when switched off`() {
        fun planned(off: RearingStep) =
            at(saturdays, plain.copy(steps = stationSteps.map { if (it.step == off) it.copy(on = false) else it }))
                .let { RearingSchedule.planned(it.series, january, it.station) }

        assertEquals(day(6, 19), planned(RearingStep.FROM_STATION).single { it.step == RearingStep.LAYING }.date)
        assertEquals(emptyList<PlannedStep>(), planned(RearingStep.LAYING).filter { it.step == RearingStep.LAYING })
    }

    @Test
    fun `RS-28 moving the day of grafting places the station tasks again instead of shifting them`() {
        val before = at(saturdays)
        val after = before.copy(series = before.series.copy(graftDate = graft.plusDays(3)))

        val changes = changes(before, after)

        // Calculated 06-07, a Monday: the next Saturday is 06-12.
        assertEquals(mapOf(RearingStep.TO_STATION to day(6, 12), RearingStep.FROM_STATION to day(6, 26), RearingStep.LAYING to day(6, 26)), changes.dates())
        assertEquals("notes 1 Bridge", changes.updated.of(RearingStep.TO_STATION).notes)
        // The notes of the eggs stay.
        assertEquals("old", changes.updated.of(RearingStep.LAYING).notes)
        assertEquals(day(6, 4), changes.updated.of(RearingStep.EMERGENCE).dueDate)
        assertEquals(tasksOf(before).size, changes.count)
    }

    @Test
    fun `RS-28 a station task whose opening day stays is left as it is`() {
        val before = at(saturdays)
        val after = before.copy(series = before.series.copy(graftDate = graft.plusDays(1)))

        assertEquals(emptyMap<RearingStep?, LocalDate>(), changes(before, after).dates())
    }

    @Test
    fun `RS-28 new opening times of the station place its tasks again, a new meeting point alone does not`() {
        val before = at(saturdays)
        val longer = saturdays.copy(openings = listOf(WeeklyOpening(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(18, 0))))
        val moved = saturdays.copy(openings = station(DayOfWeek.SUNDAY).openings)

        assertEquals(
            listOf(RearingStep.TO_STATION, RearingStep.FROM_STATION),
            changes(before, before.copy(station = longer)).updated.map { it.rearingStep },
        )
        assertEquals(day(6, 6), changes(before, before.copy(station = moved)).dates()[RearingStep.TO_STATION])
        assertEquals(0, changes(before, before.copy(station = saturdays.copy(meetingPoint = "Church"))).count)
    }

    @Test
    fun `RS-28 done station tasks keep their date and fetching counts from the day the nucs were brought`() {
        val before = at(saturdays)
        val tasks = tasksOf(before).map { if (it.rearingStep == RearingStep.TO_STATION) it.copy(dueDate = day(6, 12), doneAt = Instant.EPOCH) else it }
        val after = before.copy(station = station(DayOfWeek.SUNDAY).copy(meta = saturdays.meta))

        val changes = changes(before, after, tasks)

        assertEquals(mapOf(RearingStep.FROM_STATION to day(6, 27), RearingStep.LAYING to day(6, 27)), changes.dates())
    }

    @Test
    fun `RS-29 a task without a day any more is deleted, and made again when there is a day again`() {
        val open = at(saturdays)
        val closed = open.copy(station = saturdays.copy(seasonEnd = day(6, 1)))

        val away = changes(open, closed)
        val back = changes(closed, open, tasksOf(closed))

        assertEquals(listOf(RearingStep.TO_STATION, RearingStep.FROM_STATION, RearingStep.LAYING), away.deleted.map { it.rearingStep })
        assertEquals(listOf(day(6, 5), day(6, 19), day(6, 19)), back.created.map { it.date })
        assertEquals(3, back.count)
    }

    @Test
    fun `RS-07 a task the beekeeper deleted is not made again, nor one of a cancelled series or before today`() {
        val open = at(saturdays)
        val closed = open.copy(station = saturdays.copy(seasonEnd = day(6, 1)))
        val withoutBringing = tasksOf(open).filter { it.rearingStep != RearingStep.TO_STATION }
        val later = open.copy(series = open.series.copy(graftDate = graft.plusDays(1)))
        val cancelled = closed.copy(series = closed.series.copy(cancelledDate = january))

        assertEquals(emptyList<PlannedStep>(), changes(open, later, withoutBringing).created)
        assertEquals(emptyList<PlannedStep>(), changes(cancelled, open.copy(series = cancelled.series), emptyList()).created)
        assertEquals(listOf(RearingStep.FROM_STATION, RearingStep.LAYING), changes(closed, open, tasksOf(closed), today = day(6, 10)).created.map { it.step })
    }

    @Test
    fun `RS-27 RS-28 naming a station makes its tasks and moves the eggs to the day of fetching`() {
        val changes = changes(without, at(saturdays))

        assertEquals(listOf(RearingStep.TO_STATION, RearingStep.FROM_STATION), changes.created.map { it.step })
        assertEquals(mapOf(RearingStep.LAYING to day(6, 19)), changes.dates())
        assertEquals(3, changes.count)
    }

    @Test
    fun `RS-27 without the station its open tasks go and the eggs are due on grafting plus their day again`() {
        val before = at(saturdays)
        val after = SeriesAtStation(plain.copy(meta = before.series.meta), null)

        val changes = changes(before, after)

        assertEquals(listOf(RearingStep.TO_STATION, RearingStep.FROM_STATION), changes.deleted.map { it.rearingStep })
        assertEquals(mapOf(RearingStep.LAYING to day(6, 17)), changes.dates())
    }

    @Test
    fun `RS-26 the tasks of a series whose station is deleted move with the day of grafting`() {
        val open = at(saturdays)
        val before = open.copy(station = null)
        val after = before.copy(series = before.series.copy(graftDate = graft.plusDays(2)))

        val changes = changes(before, after, tasksOf(open))

        assertEquals(mapOf(RearingStep.TO_STATION to day(6, 7), RearingStep.FROM_STATION to day(6, 21), RearingStep.LAYING to day(6, 21)), changes.dates())
        assertEquals(emptyList<Task>(), changes.deleted)
    }

    @Test
    fun `RS-27 a new series copies the name and drone colony of its station and keeps the steps of the form`() {
        val station = saturdays.copy(droneColony = "B12")
        val typed = plain.copy(matingStationId = station.meta.id)

        assertEquals(typed.copy(matingStationName = "Station", droneColony = "B12"), RearingSchedule.naming(typed, null, station))
    }

    @Test
    fun `RS-26 RS-27 a saved series keeps its copies while it names the same station, a newly named one switches the station steps on`() {
        val station = saturdays.copy(droneColony = "B12")
        val saved = plain.copy(matingStationId = station.meta.id, matingStationName = "Old name", droneColony = "B1")
        val other = station(DayOfWeek.SUNDAY).copy(name = "Other")

        assertEquals(saved, RearingSchedule.naming(saved.copy(matingStationName = null, droneColony = null, steps = stationSteps), saved, station))

        val named = RearingSchedule.naming(plain.copy(matingStationId = station.meta.id), plain, station)
        assertEquals(stationSteps, named.steps)
        assertEquals("B12", named.droneColony)

        val removed = RearingSchedule.naming(saved.copy(matingStationId = null), saved.copy(steps = stationSteps), null)
        assertEquals(plain.copy(meta = saved.meta), removed)

        val changed = RearingSchedule.naming(saved.copy(matingStationId = other.meta.id), saved, other)
        assertEquals(saved.copy(matingStationId = other.meta.id, matingStationName = "Other", droneColony = null), changed)
    }

    @Test
    fun `RS-28 a change of a station concerns series whose station days are still ahead`() {
        val series = at(saturdays).series
        val tasks = tasksOf(at(saturdays))

        assertEquals(true, RearingSchedule.concernedByStation(series, emptyList(), graft.plusDays(28)))
        assertEquals(false, RearingSchedule.concernedByStation(series, tasks, day(6, 20)))
        // Its nucs are still to be fetched.
        assertEquals(true, RearingSchedule.concernedByStation(series, tasks, day(6, 19)))
        assertEquals(false, RearingSchedule.concernedByStation(series.copy(cancelledDate = january), tasks, january))
    }

    private companion object {
        val AT_STATION = listOf(RearingStep.TO_STATION, RearingStep.FROM_STATION, RearingStep.LAYING)
    }
}
