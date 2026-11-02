package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import java.util.UUID

/** LO-08, ADR 0034: how a colony is shown when it may have no name. */
object ColonyNames {
    /** The colony's name; without one, the number of [hive], the hive it lives in; null when it has neither. */
    fun displayName(colony: Colony, hive: Hive?): String? = colony.name ?: hive?.number?.value

    /** The display names of [colonies]; colonies without a name and without a hive are left out. */
    fun displayNames(colonies: List<Colony>, openPlacements: List<ColonyPlacement>, hiveNumbers: Map<UUID, String>): Map<UUID, String> {
        val openByColony = openPlacements.groupBy { it.colonyId }
        return colonies.mapNotNull { colony ->
            val id = colony.meta.id
            val name = colony.name ?: Placements.currentHive(id, openByColony[id].orEmpty())?.let(hiveNumbers::get)
            name?.let { id to it }
        }.toMap()
    }
}
