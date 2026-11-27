package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyGlances
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyNames
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.calculation.RecordsByColony
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import java.time.LocalDate
import java.util.UUID

/** A card with what the list filters and groups by (LO-06). */
internal data class ColonyRow(val apiaryId: UUID?, val apiaryName: String?, val hiveNumber: String?, val item: ColonyListItem) {
    /** LO-06: the display name or the hive number contains [query], ignoring case. */
    fun matches(query: String): Boolean =
        query.isBlank() || listOfNotNull(item.name, hiveNumber).any { it.contains(query.trim(), ignoreCase = true) }
}

/**
 * The cards of the colony list with the name of their apiary (LF-04, LF-05), in natural order of their hive's
 * number, colonies without a hive last by name (LO-07).
 */
internal object ColonyListItems {
    /** The rows the list shows for the filter, the apiary and the search text (LF-04, LO-06). */
    fun shown(rows: List<ColonyRow>, filter: ColonyFilter, apiaryId: UUID?, query: String): List<ColonyRow> = rows.filter { row ->
        when (filter) {
            ColonyFilter.ALL -> true
            ColonyFilter.ACTIVE -> row.item.status == ColonyStatus.ACTIVE
            ColonyFilter.OPEN_TODAY -> row.item.status == ColonyStatus.ACTIVE && !row.item.inspectedToday
        } &&
            (apiaryId == null || row.apiaryId == apiaryId) &&
            row.matches(query)
    }

    /** LO-14: the rows grouped by the name of their apiary, the group without an apiary last. */
    fun grouped(shown: List<ColonyRow>): List<ColonyGroup> = shown.groupBy({ it.apiaryName }, { it.item })
        .map { (apiaryName, colonies) -> ColonyGroup(apiaryName, colonies) }
        .sortedWith(compareBy(nullsLast(NaturalOrder)) { it.apiaryName })

    fun build(
        colonies: List<Colony>,
        placements: List<ColonyPlacement>,
        hives: List<Hive>,
        apiaries: List<Apiary>,
        inspections: List<Inspection>,
        treatments: List<Treatment>,
        seasons: SeasonIntervals,
        today: LocalDate,
        /** QN-16: the queens and their assignments, for the badge of each colony's current queen. */
        queens: List<Queen> = emptyList(),
        queenAssignments: List<QueenAssignment> = emptyList(),
    ): List<ColonyRow> {
        val queenYears = queens.mapNotNull { queen -> queen.year?.let { queen.meta.id to it } }.toMap()
        val currentQueens = Queens.currentByColony(queenAssignments)
        val hivesById = hives.associateBy { it.meta.id }
        val apiaryNames = apiaries.associate { it.meta.id to it.name }
        val records = RecordsByColony(inspections, placements, treatments)
        val sorted = colonies.map { colony -> colony to Placements.currentHive(colony.meta.id, records.placements(colony.meta.id))?.let(hivesById::get) }
            .sortedWith(compareBy<Pair<Colony, Hive?>, String?>(nullsLast(NaturalOrder)) { it.second?.number?.value }.thenBy(nullsLast(NaturalOrder)) { it.first.name })
        return sorted.map { (colony, hive) ->
            val id = colony.meta.id
            val apiaryName = hive?.apiaryId?.let(apiaryNames::get)
            val glance = ColonyGlances.of(colony, records.inspections(id), records.placements(id), records.treatments(id), seasons, today)
            ColonyRow(hive?.apiaryId?.takeIf { it in apiaryNames }, apiaryName, hive?.number?.value, ColonyListItem(
                id = colony.meta.id,
                name = ColonyNames.displayName(colony, hive),
                hiveName = hive?.displayName,
                status = colony.status,
                queenYear = currentQueens[id]?.let { queenYears[it.queenId] },
                inspectionAge = InspectionAge.of(glance.latestInspection, today),
                strength = glance.latestStrength,
                notes = ColonyNote.of(glance, colony.status, today),
                inspectedToday = records.inspections(id).any { !it.meta.isDeleted && it.date == today },
            ))
        }
    }
}
