package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.withMeta
import java.time.Instant
import java.util.UUID

data class MergeResult(val items: List<SyncItem>, val notices: List<SyncNotice>)

/**
 * Merge of local records with the file's records, see docs/04-architecture/sync-format.md ("Merge").
 * The items are the same whichever side is local; only the notices depend on it.
 */
object SyncMerge {

    /**
     * SY-31: the records of several files of the folder (main file, year files, conflict copies), one per id, chosen with
     * rules 1 and 2 as if each file were a device of its own.
     */
    fun combine(sources: List<List<SyncItem>>): List<SyncItem> =
        sources.fold(emptyList()) { combined, next -> merge(combined, next, emptyMap()).items }

    /** [base] holds the `syncedVersion` per record id. */
    fun merge(local: List<SyncItem>, remote: List<SyncItem>, base: Map<UUID, Int>): MergeResult {
        val localById = local.associateBy { it.meta.id }
        val remoteById = remote.associateBy { it.meta.id }
        val ids = (localById.keys + remoteById.keys).toList()

        val result = LinkedHashMap<UUID, SyncItem>()
        val cancelled = LinkedHashMap<UUID, Cancellation>()
        val notices = LinkedHashMap<UUID, (Map<UUID, SyncItem>) -> SyncNotice>()

        for (id in ids) {
            val l = localById[id]
            val r = remoteById[id]
            if (l == null || r == null) {
                result[id] = l ?: r!!
                continue
            }
            fun changed(item: SyncItem) = base[id]?.let { item.meta.version > it } ?: true

            if (l.meta.isDeleted == r.meta.isDeleted) {
                // Rule 1: higher version, then later updatedAt, then higher updatedBy.
                val winner = if (wins(r.meta, l.meta, byVersion = true)) r else l
                result[id] = withContent(winner, if (winner === l) r else l)
                if (!l.meta.isDeleted && changed(l) && changed(r) && l != r) {
                    notices[id] = { SyncNotice.ChangeOverwritten(subject(id, it)) }
                }
            } else {
                // Rule 2: a deletion against a change; updatedAt decides, then updatedBy.
                val alive = if (l.meta.isDeleted) r else l
                val dead = if (l.meta.isDeleted) l else r
                if (wins(alive.meta, dead.meta, byVersion = false)) {
                    result[id] = alive
                    cancelled[id] = Cancellation(deletedAt = dead.meta.deletedAt!!, winner = alive.meta)
                    notices[id] = { SyncNotice.DeletionCancelled(subject(id, it), restored = 0) }
                } else {
                    result[id] = withContent(dead, alive)
                    if (changed(alive)) notices[id] = { SyncNotice.ChangeLostToDeletion(subject(id, it)) }
                }
            }
        }

        val restoredCount = restoreCascades(localById, remoteById, cancelled, result, notices)
        val finalNotices = notices.map { (id, notice) ->
            when (val n = notice(result)) {
                is SyncNotice.DeletionCancelled -> n.copy(restored = restoredCount[id] ?: 0)
                else -> n
            }
        }
        return MergeResult(result.values.toList(), finalNotices)
    }

    private class Cancellation(val deletedAt: Instant, val winner: RecordMeta)

    /**
     * Children deleted in the same cascade as a parent whose deletion was cancelled come back with it, and so do their
     * children (a colony's inspections and their photos). Returns the number of restored records per cancelled parent.
     */
    private fun restoreCascades(
        localById: Map<UUID, SyncItem>,
        remoteById: Map<UUID, SyncItem>,
        cancelled: Map<UUID, Cancellation>,
        result: MutableMap<UUID, SyncItem>,
        notices: MutableMap<UUID, (Map<UUID, SyncItem>) -> SyncNotice>,
    ): Map<UUID, Int> {
        val counts = mutableMapOf<UUID, Int>()
        // A restored child is itself a parent whose deletion was cancelled, with the root of the chain for the count.
        val parents = LinkedHashMap<UUID, Pair<Cancellation, UUID>>()
        cancelled.forEach { (id, cancellation) -> parents[id] = cancellation to id }
        val done = mutableSetOf<UUID>()
        var progress = true
        while (progress) {
            progress = false
            for (id in result.keys.toList()) {
                if (id in done) continue
                val l = localById[id] ?: continue
                val r = remoteById[id] ?: continue
                if (l.meta.isDeleted == r.meta.isDeleted) continue
                val alive = (if (l.meta.isDeleted) r else l) as? SyncItem.Live ?: continue
                val dead = if (l.meta.isDeleted) l else r
                val parentId = alive.record.parentId ?: continue
                val (parent, root) = parents[parentId] ?: continue
                if (dead.meta.deletedAt != parent.deletedAt) continue

                if (result.getValue(id).meta.isDeleted) {
                    // The restore is a change later than the deletion, so every other device keeps it too.
                    val meta = RecordMeta(id, maxOf(l.meta.version, r.meta.version) + 1, parent.winner.updatedAt, parent.winner.updatedBy, null)
                    result[id] = SyncItem.Live(alive.record.withMeta(meta))
                } else {
                    // Already restored on another device: counted with the parent, no notice of its own.
                    notices.remove(id)
                }
                counts[root] = (counts[root] ?: 0) + 1
                parents[id] = parent to root
                done += id
                progress = true
            }
        }
        return counts
    }

    private fun wins(a: RecordMeta, b: RecordMeta, byVersion: Boolean): Boolean {
        if (byVersion && a.version != b.version) return a.version > b.version
        if (a.updatedAt != b.updatedAt) return a.updatedAt > b.updatedAt
        return a.updatedBy.toString() > b.updatedBy.toString()
    }

    /** The winner keeps the content of the other side when it is a tombstone without content. */
    private fun withContent(winner: SyncItem, other: SyncItem): SyncItem =
        if (winner is SyncItem.Tombstone && other is SyncItem.Live) SyncItem.Live(other.record.withMeta(winner.meta)) else winner

    private fun subject(id: UUID, items: Map<UUID, SyncItem>): RecordSubject = RecordSubjects.of(items.getValue(id), items)
}
