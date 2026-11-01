package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import java.time.LocalDate
import java.util.UUID

/**
 * Checks of the merged data, see docs/04-architecture/sync-format.md ("Checks After the Merge").
 * They only report; the data stays as it is.
 */
object SyncChecks {
    fun check(items: List<SyncItem>): List<SyncNotice> {
        val byId = items.associateBy { it.meta.id }
        fun isLive(id: UUID) = byId[id].let { it is SyncItem.Live && !it.meta.isDeleted }
        fun subject(id: UUID) = RecordSubjects.of(byId.getValue(id), byId)

        val live = items.filter { it is SyncItem.Live && !it.meta.isDeleted }.map { (it as SyncItem.Live).record }
        val (hidden, shown) = live.partition { record -> record.parentId?.let { !isLive(it) } ?: false }
        val notices = mutableListOf<SyncNotice>()

        shown.filterIsInstance<Hive>()
            .groupBy { it.number.value.lowercase() }.values
            .filter { it.size > 1 }
            .forEach { twins -> notices += SyncNotice.DuplicateHiveNumber(twins.first().number.value, twins.map { subject(it.meta.id) }) }

        hidden.forEach { notices += SyncNotice.HiddenRecord(subject(it.meta.id)) }

        val placements = shown.filterIsInstance<ColonyPlacement>()
        val (inLiveHives, inDeletedHives) = placements.partition { isLive(it.hiveId) }
        val groups = inLiveHives.groupBy { it.colonyId } + inLiveHives.groupBy { it.hiveId }
        groups.forEach { (ownerId, group) ->
            if (group.count { it.to == null } > 1) notices += SyncNotice.TwoOpenPlacements(subject(ownerId))
            if (group.overlapsBeyondOpen()) notices += SyncNotice.PlacementsOverlap(subject(ownerId))
        }
        inDeletedHives.filter { it.to == null }.forEach { notices += SyncNotice.OpenPlacementInDeletedHive(subject(it.colonyId)) }
        return notices
    }

    /** Two placements overlap when they share more than the move day. Two open ones are reported on their own. */
    private fun List<ColonyPlacement>.overlapsBeyondOpen(): Boolean {
        fun ColonyPlacement.end(): LocalDate = to ?: LocalDate.MAX
        return indices.any { i ->
            (i + 1 until size).any { j ->
                val a = this[i]
                val b = this[j]
                !(a.to == null && b.to == null) && a.from < b.end() && b.from < a.end()
            }
        }
    }
}
