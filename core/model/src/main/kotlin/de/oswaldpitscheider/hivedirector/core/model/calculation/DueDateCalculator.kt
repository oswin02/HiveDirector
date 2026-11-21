package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate

/** Due dates that are calculated, never stored (RM-05, RM-12). Deleted records are ignored. */
object DueDateCalculator {
    /**
     * Next inspection due date of [colony] (RM-01 to RM-04): the later of the latest inspection and the skip (RM-42), or else the first
     * placement, plus the colony's own interval or the season default for [today], moved to the end of a winter rest it falls into
     * (RM-41). Null for colonies that
     * are not `ACTIVE` and for colonies without inspection and placement.
     */
    fun nextInspectionDue(
        colony: Colony,
        inspections: List<Inspection>,
        placements: List<ColonyPlacement>,
        seasons: SeasonIntervals,
        today: LocalDate,
    ): LocalDate? {
        if (colony.status != ColonyStatus.ACTIVE) return null
        val id = colony.meta.id
        // RM-42: a skip counts like an inspection on its day.
        val base = listOfNotNull(inspections.filter { it.colonyId == id && !it.meta.isDeleted }.maxOfOrNull { it.date }, colony.inspectionSkippedOn).maxOrNull()
            ?: placements.filter { it.colonyId == id && !it.meta.isDeleted }.minOfOrNull { it.from }
            ?: return null
        val interval = colony.inspectionIntervalDays ?: seasons.intervalOn(today)
        val due = base.plusDays(interval.toLong())
        // RM-41: nothing is due in a winter rest; the first inspection after it is due on its last day.
        return seasons.restEndOn(due) ?: due
    }

    /** End of the withdrawal period (RM-12, ADR 0009): end date, or start date if empty, plus the withdrawal days. */
    fun withdrawalEnd(treatment: Treatment): LocalDate =
        (treatment.endDate ?: treatment.date).plusDays(treatment.withdrawalDays.toLong())

    /**
     * RM-13: the last day of the active withdrawal period of a colony's [treatments], i.e. the latest
     * withdrawal end after [today]; null when none is active. On its end date the period has ended.
     */
    fun withdrawalActiveUntil(treatments: List<Treatment>, today: LocalDate): LocalDate? =
        treatments.filter { !it.meta.isDeleted }.map(::withdrawalEnd).filter { it > today }.maxOrNull()
}
