package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import java.time.LocalDate
import java.util.UUID

/** Where colonies live, calculated from their placements. Deleted placements are ignored. */
object Placements {
    /** The hive of the colony's open placement, or null. */
    fun currentHive(colonyId: UUID, placements: List<ColonyPlacement>): UUID? =
        placements.live().filter { it.colonyId == colonyId && it.to == null }.latest()?.hiveId

    /** The colony of the hive's open placement, or null when the hive is empty. */
    fun currentColony(hiveId: UUID, placements: List<ColonyPlacement>): UUID? =
        placements.live().filter { it.hiveId == hiveId && it.to == null }.latest()?.colonyId

    /**
     * The hive the colony lived in on [date] (IN-06): the placement with `from` ≤ date ≤ `to`.
     * On a move day the old and the new placement both match, and the new one applies.
     */
    fun hiveOn(colonyId: UUID, date: LocalDate, placements: List<ColonyPlacement>): UUID? =
        placements.live()
            .filter { it.colonyId == colonyId && it.from <= date && (it.to == null || date <= it.to) }
            .latest()?.hiveId

    private fun List<ColonyPlacement>.live() = filterNot { it.meta.isDeleted }

    private fun List<ColonyPlacement>.latest() = maxByOrNull { it.from }
}
