package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.util.UUID

/**
 * The inspections, placements and treatments of each colony, grouped once, so a list of a thousand colonies
 * does not search all records once per colony (LO-01). Deleted records stay in; the calculations skip them.
 */
class RecordsByColony(inspections: List<Inspection>, placements: List<ColonyPlacement>, treatments: List<Treatment>) {
    private val inspections = inspections.groupBy { it.colonyId }
    private val placements = placements.groupBy { it.colonyId }
    private val treatments = treatments.groupBy { it.colonyId }

    fun inspections(colonyId: UUID): List<Inspection> = inspections[colonyId].orEmpty()

    fun placements(colonyId: UUID): List<ColonyPlacement> = placements[colonyId].orEmpty()

    fun treatments(colonyId: UUID): List<Treatment> = treatments[colonyId].orEmpty()
}
