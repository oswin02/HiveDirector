package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import java.util.UUID

object HiveNumbers {
    /** HM-13: ids of live hives whose number another live hive shares, ignoring case. Only sync can cause this. */
    fun shared(hives: List<Hive>): Set<UUID> =
        hives.filterNot { it.meta.isDeleted }
            .groupBy { it.number.value.lowercase() }.values
            .filter { it.size > 1 }
            .flatMapTo(mutableSetOf()) { twins -> twins.map { it.meta.id } }
}
