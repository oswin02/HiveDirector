package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate

/**
 * What the colony card shows at a glance (LF-04, LF-05): the date and strength of the latest inspection,
 * the end of an active withdrawal period (RM-13) and the next inspection due date (RM-01 to RM-04).
 */
data class ColonyGlance(
    val latestInspection: LocalDate?,
    /** Strength 1–5 of the latest inspection; null when it was not assessed or there is no inspection. */
    val latestStrength: Int?,
    val withdrawalUntil: LocalDate?,
    val nextInspection: LocalDate?,
)

object ColonyGlances {
    /** The glance of [colony]; the lists may hold records of other colonies and deleted records. */
    fun of(
        colony: Colony,
        inspections: List<Inspection>,
        placements: List<ColonyPlacement>,
        treatments: List<Treatment>,
        seasons: SeasonIntervals,
        today: LocalDate,
    ): ColonyGlance {
        val id = colony.meta.id
        val latest = inspections.filter { it.colonyId == id && !it.meta.isDeleted }.maxByOrNull { it.date }
        return ColonyGlance(
            latestInspection = latest?.date,
            latestStrength = latest?.strength?.value,
            withdrawalUntil = DueDateCalculator.withdrawalActiveUntil(treatments.filter { it.colonyId == id }, today),
            nextInspection = DueDateCalculator.nextInspectionDue(colony, inspections, placements, seasons, today),
        )
    }
}
