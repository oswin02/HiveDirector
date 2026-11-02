package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import java.util.UUID

/**
 * A round through an apiary (WA-05–WA-07): its active colonies by hive number, the one shown now, and which were
 * inspected or skipped. [index] is null once every colony is inspected or skipped.
 */
data class Round(
    val apiaryId: UUID,
    val colonies: List<UUID>,
    val index: Int?,
    val inspected: List<UUID> = emptyList(),
    val skipped: List<UUID> = emptyList(),
) {
    val current: UUID? get() = index?.let(colonies::get)

    val finished: Boolean get() = index == null

    /** WA-05: the position shown, e.g. 7 of [size]. */
    val number: Int get() = (index ?: colonies.size - 1) + 1

    val size: Int get() = colonies.size

    /** WA-05: the current colony's inspection was saved; on to the next one not done yet. */
    fun saved(): Round {
        val id = current ?: return this
        return copy(inspected = inspected - id + id, skipped = skipped - id).next()
    }

    /** WA-05: on without saving. */
    fun skip(): Round {
        val id = current ?: return this
        return copy(skipped = if (id in inspected) skipped else skipped - id + id).next()
    }

    /** WA-06, WA-07: shows [colonyId], or null when it is not part of this round. */
    fun jumpTo(colonyId: UUID): Round? = colonies.indexOf(colonyId).takeIf { it >= 0 }?.let { copy(index = it) }

    /** The next colony after the current one that is neither inspected nor skipped, from the start again if needed. */
    private fun next(): Round {
        val done = (inspected + skipped).toSet()
        val from = (index ?: -1) + 1
        val order = (from until colonies.size) + (0 until from)
        return copy(index = order.firstOrNull { colonies[it] !in done })
    }

    companion object {
        /** WA-05: the active colonies living in hives of [apiaryId], by hive number in natural order (LO-07). */
        fun start(apiaryId: UUID, colonies: List<Colony>, placements: List<ColonyPlacement>, hives: List<Hive>): Round {
            val hivesHere = hives.filter { it.apiaryId == apiaryId && !it.meta.isDeleted }.associateBy { it.meta.id }
            val active = colonies.filter { it.status == ColonyStatus.ACTIVE && !it.meta.isDeleted }.associateBy { it.meta.id }
            val order = placements
                .filter { it.to == null && !it.meta.isDeleted && it.hiveId in hivesHere && it.colonyId in active }
                .sortedWith(compareBy(NaturalOrder) { hivesHere.getValue(it.hiveId).number.value })
                .map { it.colonyId }
                .distinct()
            return Round(apiaryId, order, index = if (order.isEmpty()) null else 0)
        }
    }
}
