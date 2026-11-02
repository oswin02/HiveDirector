package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate

/** Something due on [date]: shown in the due overview (RM-37) and notified on its day (RM-38). */
sealed interface DueItem {
    val date: LocalDate

    /** The colony it belongs to; null for a general reminder. */
    val colony: Colony?

    data class InspectionDue(override val colony: Colony, override val date: LocalDate) : DueItem

    data class WithdrawalEnds(val treatment: Treatment, override val colony: Colony?, override val date: LocalDate) : DueItem

    data class ReminderDue(val reminder: Reminder, override val colony: Colony?) : DueItem {
        override val date: LocalDate get() = reminder.dueDate
    }
}

/** Everything due, calculated from the current data (RM-05, RM-12, RM-37). */
object DueItems {
    fun list(
        colonies: List<Colony>,
        placements: List<ColonyPlacement>,
        inspections: List<Inspection>,
        treatments: List<Treatment>,
        reminders: List<Reminder>,
        seasons: SeasonIntervals,
        today: LocalDate,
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
        val remindersDue = reminders.filter { !it.meta.isDeleted && it.doneAt == null }.map { DueItem.ReminderDue(it, it.colonyId?.let(byId::get)) }
        // Sorted by date, so overdue items come first; items of one day in a fixed order.
        return (inspectionsDue + withdrawalEnds + remindersDue).sortedWith(compareBy({ it.date }, { it.kind }, { it.name }))
    }

    private val DueItem.kind: Int
        get() = when (this) {
            is DueItem.InspectionDue -> 0
            is DueItem.WithdrawalEnds -> 1
            is DueItem.ReminderDue -> 2
        }

    private val DueItem.name: String
        get() = if (this is DueItem.ReminderDue) reminder.title else colony?.name.orEmpty()
}
