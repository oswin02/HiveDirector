package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.validation.normalizeText
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/** RS-06: a step that gets a task: when it is due, the colony it is about and, at a mating station, what its notes hold (RS-28). */
data class PlannedStep(val step: RearingStep, val date: LocalDate, val colonyId: UUID?, val visit: StationVisit? = null)

/** A series with the live mating station it names; [station] is null without one and for a deleted one (RS-26). */
data class SeriesAtStation(val series: RearingSeries, val station: MatingStation?)

/** RS-07, RS-28: what happens to the tasks of a changed series: tasks changed, tasks that go and tasks that come. */
data class TaskChanges(val updated: List<Task>, val deleted: List<Task>, val created: List<PlannedStep>) {
    /** RS-07: the number the app says. */
    val count: Int get() = updated.size + deleted.size + created.size
}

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
     * RS-06: the tasks a new series gets, in the order of the table: each step switched on that has a date not before [today].
     * With its mating [station] the station steps and the eggs are placed on its days (RS-28); without one the station steps
     * get none.
     */
    fun planned(series: RearingSeries, today: LocalDate, station: MatingStation? = null): List<PlannedStep> {
        val state = SeriesAtStation(series, station)
        return RearingStep.entries.filter { series.plan(it)?.on == true }
            .mapNotNull { step -> slot(state, step)?.let { planned(state, step, it) } }
            .filter { it.date >= today }
    }

    /**
     * RS-07, RS-28: what happens to [tasks], the live tasks of a series, when the series or its station changes from [before]
     * to [after]. Open tasks move with the day of grafting and the colonies. With a mating station, or once it is no longer
     * named, the station tasks and the eggs are placed again instead; one without a day goes (RS-29), and one that has a day
     * only now is made. Tasks of a series whose station is deleted move with the day of grafting like the others (RS-26).
     */
    fun changes(before: SeriesAtStation, after: SeriesAtStation, tasks: List<Task>, today: LocalDate, texts: RearingTaskTexts): TaskChanges {
        val series = after.series
        val placedAgain = if (series.matingStationId != null) after.station != null else before.series.matingStationId != null
        val broughtOn = tasks.firstOrNull { it.rearingStep == RearingStep.TO_STATION && it.doneAt != null }?.dueDate
        val updated = mutableListOf<Task>()
        val deleted = mutableListOf<Task>()
        for (task in tasks.filter { it.doneAt == null }) {
            val step = task.rearingStep
            val again = placedAgain && step != null && step.placedByStation
            var changed = moved(task, before.series, series, shift = !again)
            if (again) {
                val slot = slot(after, step, broughtOn)
                if (slot == null) {
                    deleted += task
                    continue
                }
                if (slot != slot(before, step, broughtOn)) {
                    changed = changed.copy(dueDate = slot.date)
                    val visit = planned(after, step, slot).visit
                    if (visit != null) changed = changed.copy(notes = normalizeText(texts.of(step, series.name, visit).notes))
                }
            }
            if (changed != task) updated += changed
        }
        val created = if (!placedAgain || series.cancelledDate != null) {
            emptyList()
        } else {
            RearingStep.entries.filter { step -> step.placedByStation && series.plan(step)?.on == true && tasks.none { it.rearingStep == step } }
                .mapNotNull { step -> slot(after, step, broughtOn)?.takeIf { slot(before, step, broughtOn) == null }?.let { planned(after, step, it) } }
                .filter { it.date >= today }
        }
        return TaskChanges(updated, deleted, created)
    }

    /**
     * RS-26, RS-27: [series] as typed, with what it keeps of its station. While it names the same station as [saved], the
     * copies stay; a newly named [station] is copied. A saved series that gains a station switches the station steps on,
     * one that loses it switches them off; the steps of a new series are those of its form.
     */
    fun naming(series: RearingSeries, saved: RearingSeries?, station: MatingStation?): RearingSeries {
        if (saved != null && series.matingStationId == saved.matingStationId) {
            return series.copy(matingStationName = saved.matingStationName, droneColony = saved.droneColony, steps = saved.steps)
        }
        val steps = when {
            saved == null -> series.steps
            (saved.matingStationId == null) == (series.matingStationId == null) -> saved.steps
            else -> stationSteps(saved.steps, named = series.matingStationId != null)
        }
        return series.copy(matingStationName = station?.name, droneColony = station?.droneColony, steps = steps)
    }

    /** RS-27: the steps with the station steps switched on when a station is [named], off otherwise. */
    fun stationSteps(steps: List<RearingStepPlan>, named: Boolean): List<RearingStepPlan> =
        steps.map { if (it.step.atStation) it.copy(on = named) else it }

    /**
     * RS-28: whether a change of its mating station places the tasks of [series] again: not once it is cancelled, or once
     * day 28 after grafting is past and none of its open station tasks is due [today] or later.
     */
    fun concernedByStation(series: RearingSeries, tasks: List<Task>, today: LocalDate): Boolean = series.cancelledDate == null &&
        (series.graftDate.plusDays(RUNNING_DAYS) >= today || tasks.any { it.doneAt == null && it.rearingStep?.placedByStation == true && it.dueDate >= today })

    /**
     * RS-28: the date of [step]: with the [days] of a mating station those of bringing and fetching for the station steps and
     * the eggs, null when there is none (RS-29); without them the calculated date.
     */
    fun dateOf(graftDate: LocalDate, steps: List<RearingStepPlan>, step: RearingStep, days: StationDays?): LocalDate? = when {
        days == null || !step.placedByStation -> date(graftDate, steps, step)
        step == RearingStep.TO_STATION -> days.bringing
        else -> days.fetching
    }

    /** RS-29: what to say about the [days], while one of the steps they place is switched on. */
    fun stationHint(steps: List<RearingStepPlan>, days: StationDays?): StationHint? =
        days?.hint?.takeIf { steps.any { it.step.placedByStation && it.on } }

    /** When a step is due and what that depends on; a task is placed again only when this changes. */
    private data class Slot(val date: LocalDate, val stationId: UUID?, val hours: List<OpeningHours> = emptyList())

    /** The slot of [step], or null when it has no day (RS-29) or is a station step of a series without a station. */
    private fun slot(state: SeriesAtStation, step: RearingStep, broughtOn: LocalDate? = null): Slot? {
        val series = state.series
        val stationId = series.matingStationId
        if (!step.placedByStation || stationId == null) {
            return if (step.atStation) null else Slot(date(series.graftDate, series.steps, step), null)
        }
        // A deleted station says nothing about its days any more.
        val station = state.station ?: return Slot(date(series.graftDate, series.steps, step), stationId)
        val days = StationSchedule.days(station, series.graftDate, series.steps, broughtOn)
        val date = dateOf(series.graftDate, series.steps, step, days) ?: return null
        return Slot(date, stationId, if (step.atStation) StationSchedule.hoursOn(station, date) else emptyList())
    }

    private fun planned(state: SeriesAtStation, step: RearingStep, slot: Slot) = PlannedStep(
        step, slot.date, colonyOf(state.series, step), state.station?.takeIf { step.atStation }?.let { StationSchedule.visit(it, slot.date) },
    )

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
     * moved, unless [shift] is off, and given the new starter or finisher when the colony of its step changed. The record data
     * is not touched.
     */
    fun moved(task: Task, before: RearingSeries, after: RearingSeries, shift: Boolean = true): Task {
        val days = if (shift) ChronoUnit.DAYS.between(before.graftDate, after.graftDate) else 0L
        val dated = task.copy(dueDate = task.dueDate.plusDays(days))
        val step = task.rearingStep ?: return dated
        val colonyId = colonyOf(after, step)
        if (step.colony == null || colonyId == colonyOf(before, step)) return dated
        // WA-03: a task names one subject only.
        return if (colonyId == null) dated.copy(colonyId = null) else dated.copy(colonyId = colonyId, apiaryId = null, containerId = null)
    }
}
