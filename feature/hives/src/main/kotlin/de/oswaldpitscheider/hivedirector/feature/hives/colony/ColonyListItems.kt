package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyGlances
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.RecordsByColony
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import java.time.LocalDate

/** The cards of the colony list with the name of their apiary (LF-04, LF-05). */
internal object ColonyListItems {
    fun build(
        colonies: List<Colony>,
        placements: List<ColonyPlacement>,
        hives: List<Hive>,
        apiaries: List<Apiary>,
        inspections: List<Inspection>,
        treatments: List<Treatment>,
        seasons: SeasonIntervals,
        today: LocalDate,
    ): List<Pair<String?, ColonyListItem>> {
        val hivesById = hives.associateBy { it.meta.id }
        val apiaryNames = apiaries.associate { it.meta.id to it.name }
        val records = RecordsByColony(inspections, placements, treatments)
        return colonies.map { colony ->
            val id = colony.meta.id
            val hive = Placements.currentHive(id, records.placements(id))?.let(hivesById::get)
            val apiaryName = hive?.apiaryId?.let(apiaryNames::get)
            val glance = ColonyGlances.of(colony, records.inspections(id), records.placements(id), records.treatments(id), seasons, today)
            apiaryName to ColonyListItem(
                id = colony.meta.id,
                name = colony.name,
                hiveName = hive?.displayName,
                status = colony.status,
                queenYear = colony.queenYear,
                inspectionAge = InspectionAge.of(glance.latestInspection, today),
                strength = glance.latestStrength,
                notes = ColonyNote.of(glance, colony.status, today),
            )
        }
    }
}
