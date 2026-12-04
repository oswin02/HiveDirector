package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.Task
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/** RS-06: a step that gets a task: when it is due and the colony it is about. */
data class PlannedStep(val step: RearingStep, val date: LocalDate, val colonyId: UUID?)

/** The dates and tasks of a rearing series (RS-01 to RS-07). */
object RearingSchedule {
    /** RS-02: a series runs at least until this day after grafting. */
    const val RUNNING_DAYS = 28L

    /** RS-05: the date of [step] in the plan [steps]; fetching from the station counts from bringing (RS-28). */
    fun date(graftDate: LocalDate, steps: List<RearingStepPlan>, step: RearingStep): LocalDate {
        fun day(of: RearingStep) = (steps.firstOrNull { it.step == of }?.day ?: of.day).toLong()
        val from = if (step == RearingStep.FROM_STATION) day(RearingStep.TO_STATION) else 0L
        return graftDate.plusDays(from + day(step))
    }

    fun colonyOf(series: RearingSeries, step: RearingStep): UUID? = when (step.colony) {
        StepColony.STARTER -> series.starterColonyId
        StepColony.FINISHER -> series.finisherColonyId
        null -> null
    }

    /**
     * RS-06: the tasks a new series gets, in the order of the table: each step switched on whose date is not before [today].
     * The station steps belong to a mating station and are placed on its opening days (RS-28); without one they get none.
     */
    fun planned(series: RearingSeries, today: LocalDate): List<PlannedStep> =
        RearingStep.entries.filter { !it.atStation && series.plan(it)?.on == true }
            .map { PlannedStep(it, date(series.graftDate, series.steps, it), colonyOf(series, it)) }
            .filter { it.date >= today }

    /** RS-02: not cancelled, and day 28 after grafting is today or later or a task is open. */
    fun isRunning(series: RearingSeries, openTasks: Boolean, today: LocalDate): Boolean =
        series.cancelledDate == null && (openTasks || series.graftDate.plusDays(RUNNING_DAYS) >= today)

    /** RS-04: "day +5"; negative before the day of grafting. */
    fun daysSinceGrafting(graftDate: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(graftDate, today)

    /** RS-01: "<year>-<n>", n one above the series of that year and above any number already used in such a name. */
    fun proposedName(all: List<RearingSeries>, year: Int): String {
        val used = all.mapNotNull { it.name.removePrefix("$year-").takeIf { rest -> rest != it.name }?.toIntOrNull() }
        val highest = maxOf(all.count { it.graftDate.year == year }, used.maxOrNull() ?: 0)
        return "$year-${highest + 1}"
    }

    /** RS-05: the steps of the series saved last, the table without one. */
    fun stepsForNew(all: List<RearingSeries>): List<RearingStepPlan> = all.maxByOrNull { it.meta.updatedAt }?.steps ?: RearingStep.table()

    /**
     * RS-07: the open task [task] of a series after it changed from [before] to [after]: moved by the days the day of grafting
     * moved, and given the new starter or finisher when the colony of its step changed. The record data is not touched.
     */
    fun moved(task: Task, before: RearingSeries, after: RearingSeries): Task {
        val dated = task.copy(dueDate = task.dueDate.plusDays(ChronoUnit.DAYS.between(before.graftDate, after.graftDate)))
        val step = task.rearingStep ?: return dated
        val colonyId = colonyOf(after, step)
        if (step.colony == null || colonyId == colonyOf(before, step)) return dated
        // WA-03: a task names one subject only.
        return if (colonyId == null) dated.copy(colonyId = null) else dated.copy(colonyId = colonyId, apiaryId = null, containerId = null)
    }
}
