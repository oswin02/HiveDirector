package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.WeeklyOpeningInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

/** RS-23, RS-26 to RS-28: mating stations and the series that name them. */
@RunWith(AndroidJUnit4::class)
class RoomMatingStationRepositoryTest : DatabaseTest() {

    private val stations by lazy { RoomMatingStationRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val rearing by lazy { RoomRearingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val texts = RearingTaskTexts { step, series, visit ->
        RearingTaskText("${step.code} $series", visit?.let { "visit ${it.hours.size} ${it.meetingPoint}" } ?: "notes ${step.code}")
    }
    private val person = UUID.fromString("00000000-0000-0000-0000-0000000000aa")

    // "Today" is 2026-06-15. Grafted Saturday 06-20: calculated bringing Sunday 07-05, fetching 07-19, eggs 07-18.
    private val graft = LocalDate.of(2026, 6, 20)

    private fun day(month: Int, day: Int) = LocalDate.of(2026, month, day)

    private fun input(weekday: DayOfWeek = DayOfWeek.SATURDAY, name: String = "Hochtal", end: LocalDate? = null) = MatingStationInput(
        name = name, droneColony = "B12", seasonEnd = end, meetingPoint = "Bridge",
        openings = listOf(WeeklyOpeningInput(weekday, LocalTime.of(8, 0), LocalTime.of(12, 0))),
    )

    private suspend fun station(input: MatingStationInput = input()): MatingStation = (stations.create(input) as WriteResult.Saved).value

    private suspend fun series(station: MatingStation?, steps: Boolean = true): RearingSeries {
        val plans = RearingStep.table().map { if (it.step.atStation) it.copy(on = steps) else it }
        val request = RearingSeriesRequest(RearingSeriesInput("2026-1", graft, steps = plans, matingStationId = station?.meta?.id), texts, person)
        return (rearing.create(request) as WriteResult.Saved).value
    }

    private suspend fun change(station: MatingStation, input: MatingStationInput) =
        (stations.update(station.meta.id, MatingStationRequest(input, texts, person)) as WriteResult.Saved).value

    private suspend fun change(series: RearingSeries, input: RearingSeriesInput) =
        (rearing.update(series.meta.id, RearingSeriesRequest(input, texts, person)) as WriteResult.Saved).value

    private suspend fun tasksOf(series: RearingSeries): Map<RearingStep?, Task> = rearing.observeTasks(series.meta.id).first().associateBy { it.rearingStep }

    private suspend fun stationDates(series: RearingSeries) =
        tasksOf(series).let { all -> listOf(RearingStep.TO_STATION, RearingStep.FROM_STATION, RearingStep.LAYING).map { all[it]?.dueDate } }

    @Test
    fun `RS-23 a station is created, read, listed by name and a rejected input writes nothing`() = runTest {
        val second = station(input(name = "Tal"))
        val first = station(input(name = "alm"))

        val rejected = stations.create(MatingStationInput())

        assertEquals(setOf(ValidationError.STATION_NAME_MISSING), (rejected as WriteResult.Rejected).errors)
        assertEquals(listOf(first, second), stations.observeAll().first())
        assertEquals(second, stations.observe(second.meta.id).first())
    }

    @Test
    fun `RS-26 a station is changed in the same record and deleted, series keep what they copied`() = runTest {
        val station = station()
        val series = series(station)
        later()

        val changed = change(station, input(name = "Neu").copy(droneColony = "C3")).station
        assertEquals(station.meta.id, changed.meta.id)
        assertEquals(2, changed.meta.version)

        stations.delete(station.meta.id)

        assertNull(stations.observe(station.meta.id).first())
        val kept = rearing.observeSeries(series.meta.id).first()!!
        assertEquals(listOf("Hochtal", "B12"), listOf(kept.matingStationName, kept.droneColony))
        assertEquals(listOf(day(7, 11), day(7, 25), day(7, 25)), stationDates(kept))
    }

    @Test
    fun `RS-27 RS-28 a new series with a station copies it and gets its tasks on opening days`() = runTest {
        val series = series(station())
        val made = tasksOf(series)

        assertEquals(listOf("Hochtal", "B12"), listOf(series.matingStationName, series.droneColony))
        assertEquals(listOf(day(7, 11), day(7, 25), day(7, 25)), stationDates(series))
        assertEquals("visit 1 Bridge", made[RearingStep.TO_STATION]?.notes)
        assertEquals("notes LAYING", made[RearingStep.LAYING]?.notes)
        assertEquals(person, made[RearingStep.FROM_STATION]?.personId)
    }

    @Test
    fun `RS-27 a newly named station has to exist`() = runTest {
        val result = rearing.create(RearingSeriesRequest(RearingSeriesInput("2026-1", graft, matingStationId = UUID(9, 9)), texts, null))

        assertEquals(setOf(ValidationError.REARING_STATION_MISSING), (result as WriteResult.Rejected).errors)
    }

    @Test
    fun `RS-07 RS-28 moving the day of grafting places the station tasks again`() = runTest {
        val station = station()
        val series = series(station)
        later()

        val update = change(series, RearingSeriesInput("2026-1", graft.plusDays(7), matingStationId = station.meta.id))

        assertEquals(listOf(day(7, 18), day(8, 1), day(8, 1)), stationDates(update.series))
        assertEquals(tasksOf(series).size, update.changedTasks)
        assertEquals("B12", update.series.droneColony)
    }

    @Test
    fun `RS-27 naming a station on a saved series switches its steps on and makes the tasks, removing it takes them away`() = runTest {
        val station = station()
        val plain = series(null, steps = false)
        later()

        val named = change(plain, RearingSeriesInput("2026-1", graft, matingStationId = station.meta.id))

        assertEquals(listOf(true, true), RearingStep.entries.filter { it.atStation }.map { named.series.plan(it)?.on })
        assertEquals(listOf(day(7, 11), day(7, 25), day(7, 25)), stationDates(named.series))
        assertEquals(3, named.changedTasks)
        assertEquals(person, tasksOf(plain)[RearingStep.TO_STATION]?.personId)

        later()
        val removed = change(plain, RearingSeriesInput("2026-1", graft))

        assertNull(removed.series.matingStationName)
        assertEquals(listOf(null, null, day(7, 18)), stationDates(removed.series))
        assertEquals(3, removed.changedTasks)
    }

    @Test
    fun `RS-28 RS-29 new opening times of a station place the open station tasks of its series again`() = runTest {
        val station = station()
        val series = series(station)
        val other = series(null)
        later()

        val moved = change(station, input(DayOfWeek.SUNDAY))

        assertEquals(listOf(day(7, 5), day(7, 19), day(7, 19)), stationDates(series))
        assertEquals(3, moved.changedTasks)
        assertEquals(listOf(null, null, day(7, 18)), stationDates(other))

        later()
        assertEquals(3, change(station, input(DayOfWeek.SUNDAY, end = day(7, 1))).changedTasks)
        assertEquals(listOf(null, null, null), stationDates(series))

        later()
        assertEquals(3, change(station, input()).changedTasks)
        assertEquals(listOf(day(7, 11), day(7, 25), day(7, 25)), stationDates(series))
    }

    @Test
    fun `RS-07 RS-28 a cancelled series gets no task from a changed station`() = runTest {
        val station = station(input(end = day(7, 1)))
        val series = series(station)
        rearing.cancel(series.meta.id, day(6, 15))
        later()

        assertEquals(0, change(station, input()).changedTasks)
        assertEquals(emptyMap<RearingStep?, Task>(), tasksOf(series))
    }

    @Test
    fun `RS-26 an unknown station is not found`() = runTest {
        assertEquals(WriteResult.NotFound, stations.delete(UUID(9, 9)))
        assertEquals(WriteResult.NotFound, stations.update(UUID(9, 9), MatingStationRequest(input(), texts, null)))
    }
}
