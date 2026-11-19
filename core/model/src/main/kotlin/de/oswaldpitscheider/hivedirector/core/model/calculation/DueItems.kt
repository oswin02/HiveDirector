package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate
import java.util.UUID

/** Something due on [date]: shown in the due overview (RM-37) and notified on its day (RM-38). */
sealed interface DueItem {
    val date: LocalDate

    /** The colony it belongs to; null for a general task. */
    val colony: Colony?

    data class InspectionDue(override val colony: Colony, override val date: LocalDate) : DueItem

    data class WithdrawalEnds(val treatment: Treatment, override val colony: Colony?, override val date: LocalDate) : DueItem

    /** RM-40: the out-wintering of [assessment] is still to be entered; due in the spring after its year. */
    data class OutWinteringOpen(val assessment: BreedingAssessment, override val colony: Colony) : DueItem {
        override val date: LocalDate get() = DueItems.outWinteringDue(assessment)
    }

    data class TaskDue(val task: Task, override val colony: Colony?) : DueItem {
        override val date: LocalDate get() = task.dueDate
    }
}

/** Everything due, calculated from the current data (RM-05, RM-12, RM-37). */
object DueItems {
    fun list(
        colonies: List<Colony>,
        placements: List<ColonyPlacement>,
        inspections: List<Inspection>,
        treatments: List<Treatment>,
        tasks: List<Task>,
        seasons: SeasonIntervals,
        today: LocalDate,
        assessments: List<BreedingAssessment> = emptyList(),
    ): List<DueItem> {
        val byId = colonies.filter { !it.meta.isDeleted }.associateBy { it.meta.id }
        val records = RecordsByColony(inspections, placements, emptyList())
        // RM-04: nextInspectionDue gives a date only for active colonies.
        val inspectionsDue = byId.values.mapNotNull { colony ->
            val id = colony.meta.id
            DueDateCalculator.nextInspectionDue(colony, records.inspections(id), records.placements(id), seasons, today)
                ?.let { DueItem.InspectionDue(colony, it) }
        }
        // A withdrawal end stays listed until its day, when it is notified (RM-12).
        val withdrawalEnds = treatments.filter { !it.meta.isDeleted }.mapNotNull { treatment ->
            DueDateCalculator.withdrawalEnd(treatment).takeIf { it >= today }?.let { DueItem.WithdrawalEnds(treatment, byId[treatment.colonyId], it) }
        }
        val tasksDue = tasks.filter { !it.meta.isDeleted && it.doneAt == null }.map { DueItem.TaskDue(it, it.colonyId?.let(byId::get)) }
        // RM-40: an in-wintering without an out-wintering of a colony that is still active.
        val outWinterings = assessments.filter { !it.meta.isDeleted && it.winteringIn != null && it.winteringOut == null }.mapNotNull { assessment ->
            byId[assessment.colonyId]?.takeIf { it.status == ColonyStatus.ACTIVE }?.let { DueItem.OutWinteringOpen(assessment, it) }
        }
        // Sorted by date, so overdue items come first; items of one day in a fixed order.
        return (inspectionsDue + withdrawalEnds + outWinterings + tasksDue).sortedWith(compareBy({ it.date }, { it.kind }, { it.name }))
    }

    /** RM-40: 1 March of the year after the in-wintering, the spring of the out-wintering (BT-06). */
    fun outWinteringDue(assessment: BreedingAssessment): LocalDate = LocalDate.of(assessment.year + 1, 3, 1)

    /** WA-04: only the tasks of [me] and those without a person; inspections and withdrawal ends always stay. */
    fun mine(items: List<DueItem>, me: UUID?): List<DueItem> =
        items.filter { it !is DueItem.TaskDue || it.task.personId == null || it.task.personId == me }

    private val DueItem.kind: Int
        get() = when (this) {
            is DueItem.InspectionDue -> 0
            is DueItem.WithdrawalEnds -> 1
            is DueItem.OutWinteringOpen -> 2
            is DueItem.TaskDue -> 3
        }

    private val DueItem.name: String
        get() = if (this is DueItem.TaskDue) task.title else colony?.name.orEmpty()
}
