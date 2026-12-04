package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// RS-02, RS-04 to RS-07: the dates and tasks of a rearing series.
class RearingScheduleTest {

    private val graft = LocalDate.of(2027, 5, 20)
    private val starter = UUID(0, 10)
    private val finisher = UUID(0, 11)
    private var next = 100L

    private fun meta(updatedAt: Instant = Instant.EPOCH) = RecordMeta(UUID(0, next++), 1, updatedAt, UUID(0, 2), null)

    private fun series(name: String = "2027-1", date: LocalDate = graft, updatedAt: Instant = Instant.EPOCH, steps: List<RearingStepPlan> = RearingStep.table()) =
        RearingSeries(meta(updatedAt), name, date, starterColonyId = starter, finisherColonyId = finisher, steps = steps)

    private fun steps(vararg changed: RearingStepPlan) = RearingStep.table().map { plan -> changed.firstOrNull { it.step == plan.step } ?: plan }

    @Test
    fun `RS-05 the date of a step counts from grafting, fetching from the station counts from bringing`() {
        val steps = steps(RearingStepPlan(RearingStep.TO_STATION, 16, true))

        assertEquals(LocalDate.of(2027, 5, 11), RearingSchedule.date(graft, steps, RearingStep.FINISHER_PREPARE))
        assertEquals(graft, RearingSchedule.date(graft, steps, RearingStep.GRAFT))
        assertEquals(LocalDate.of(2027, 6, 17), RearingSchedule.date(graft, steps, RearingStep.LAYING))
        assertEquals(LocalDate.of(2027, 6, 19), RearingSchedule.date(graft, steps, RearingStep.FROM_STATION))
    }

    @Test
    fun `RS-06 a task for each step switched on, with the colony of the step`() {
        val planned = RearingSchedule.planned(series(), today = LocalDate.of(2027, 1, 1))

        assertEquals(
            listOf(
                PlannedStep(RearingStep.FINISHER_PREPARE, LocalDate.of(2027, 5, 11), finisher),
                PlannedStep(RearingStep.STARTER_PREPARE, LocalDate.of(2027, 5, 19), starter),
                PlannedStep(RearingStep.GRAFT, graft, starter),
                PlannedStep(RearingStep.ACCEPTANCE, LocalDate.of(2027, 5, 21), starter),
                PlannedStep(RearingStep.CAPPING, LocalDate.of(2027, 5, 25), finisher),
                PlannedStep(RearingStep.CELLS_OUT, LocalDate.of(2027, 5, 30), finisher),
                PlannedStep(RearingStep.EMERGENCE, LocalDate.of(2027, 6, 1), null),
                PlannedStep(RearingStep.LAYING, LocalDate.of(2027, 6, 17), null),
            ),
            planned,
        )
    }

    @Test
    fun `RS-06 a step before today gets no task, one of today does, and station steps none without a station`() {
        val series = series(steps = steps(RearingStepPlan(RearingStep.TO_STATION, 15, true), RearingStepPlan(RearingStep.FROM_STATION, 14, true)))

        val planned = RearingSchedule.planned(series, today = LocalDate.of(2027, 5, 25))

        assertEquals(listOf(RearingStep.CAPPING, RearingStep.CELLS_OUT, RearingStep.EMERGENCE, RearingStep.LAYING), planned.map { it.step })
    }

    @Test
    fun `RS-02 running while not cancelled and day 28 is today or later or a task is open`() {
        val series = series()

        assertTrue(RearingSchedule.isRunning(series, openTasks = false, today = graft.plusDays(28)))
        assertFalse(RearingSchedule.isRunning(series, openTasks = false, today = graft.plusDays(29)))
        assertTrue(RearingSchedule.isRunning(series, openTasks = true, today = graft.plusDays(90)))
        assertFalse(RearingSchedule.isRunning(series.copy(cancelledDate = graft), openTasks = true, today = graft))
    }

    @Test
    fun `RS-04 the day since grafting is negative before it`() {
        assertEquals(5, RearingSchedule.daysSinceGrafting(graft, graft.plusDays(5)))
        assertEquals(-9, RearingSchedule.daysSinceGrafting(graft, graft.minusDays(9)))
    }

    @Test
    fun `RS-01 the proposed name is the year and one above the series of that year`() {
        assertEquals("2027-1", RearingSchedule.proposedName(listOf(series("2026-1", LocalDate.of(2026, 5, 1))), 2027))
        assertEquals("2027-3", RearingSchedule.proposedName(listOf(series("2027-1"), series("Carnica")), 2027))
        // A deleted series leaves a gap; the proposal does not repeat a name.
        assertEquals("2027-5", RearingSchedule.proposedName(listOf(series("2027-4")), 2027))
    }

    @Test
    fun `RS-05 a new series starts with the steps of the series saved last, the table otherwise`() {
        val old = series(date = LocalDate.of(2027, 7, 1), updatedAt = Instant.ofEpochSecond(10), steps = steps(RearingStepPlan(RearingStep.DRONES, -30, true)))
        val last = series(date = LocalDate.of(2026, 5, 1), updatedAt = Instant.ofEpochSecond(20), steps = steps(RearingStepPlan(RearingStep.LAYING, 24, false)))

        assertEquals(RearingStep.table(), RearingSchedule.stepsForNew(emptyList()))
        assertEquals(last.steps, RearingSchedule.stepsForNew(listOf(old, last)))
    }

    private fun task(step: RearingStep, date: LocalDate, colony: UUID?) =
        Task(meta(), colony, date, step.code, rearingSeriesId = UUID(0, 1), rearingStep = step)

    @Test
    fun `RS-07 moving the day of grafting moves a task by the same number of days`() {
        val before = series()
        val moved = task(RearingStep.CAPPING, LocalDate.of(2027, 5, 27), finisher)

        assertEquals(moved.copy(dueDate = LocalDate.of(2027, 5, 30)), RearingSchedule.moved(moved, before, before.copy(graftDate = graft.plusDays(3))))
        assertEquals(moved, RearingSchedule.moved(moved, before, before.copy(notes = "x")))
    }

    @Test
    fun `RS-07 a changed starter or finisher moves the tasks of its steps to the new colony`() {
        val before = series()
        val other = UUID(0, 12)
        val after = before.copy(starterColonyId = other, finisherColonyId = null)
        val graftTask = task(RearingStep.GRAFT, graft, starter)
        val capping = task(RearingStep.CAPPING, graft.plusDays(5), finisher)
        val emergence = task(RearingStep.EMERGENCE, graft.plusDays(12), UUID(0, 50))
        // A task the beekeeper moved to an apiary gets the new colony instead, it names one subject only.
        val atApiary = task(RearingStep.ACCEPTANCE, graft.plusDays(1), null).copy(apiaryId = UUID(0, 60))

        assertEquals(graftTask.copy(colonyId = other), RearingSchedule.moved(graftTask, before, after))
        assertEquals(capping.copy(colonyId = null), RearingSchedule.moved(capping, before, after))
        assertEquals(emergence, RearingSchedule.moved(emergence, before, after))
        assertEquals(atApiary.copy(colonyId = other, apiaryId = null), RearingSchedule.moved(atApiary, before, after))
    }
}
