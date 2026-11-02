package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import java.util.UUID

/** Where each colony stands now: the apiary of the hive of its open placement (LO-09, LO-11). */
object ColonyApiaries {
    /** Colony id to apiary id; colonies without a hive, or in a hive without an apiary, are left out. */
    fun of(openPlacements: List<ColonyPlacement>, hives: List<Hive>): Map<UUID, UUID> {
        val apiaryOfHive = hives.mapNotNull { hive -> hive.apiaryId?.let { hive.meta.id to it } }.toMap()
        return openPlacements.filter { it.to == null && !it.meta.isDeleted }
            .mapNotNull { placement -> apiaryOfHive[placement.hiveId]?.let { placement.colonyId to it } }
            .toMap()
    }
}
