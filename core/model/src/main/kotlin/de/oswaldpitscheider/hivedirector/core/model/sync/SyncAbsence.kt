package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.withMeta
import java.time.Instant
import java.util.UUID

/** The corrections of the local records before a merge, for a device long away or a wrong clock (ADR 0128). */
object SyncAbsence {

    /**
     * SY-36: a local deletion not synced yet ([base] holds the `syncedVersion` per id) and dated before [cutoff] gets
     * [now] as its time and a version one higher, so the tombstone cleanup does not undo it.
     */
    fun redateOldDeletions(local: List<SyncItem>, base: Map<UUID, Int>, cutoff: Instant, now: Instant): List<SyncItem> = local.map { item ->
        val deletedAt = item.meta.deletedAt
        if (item is SyncItem.Live && deletedAt != null && deletedAt.isBefore(cutoff) && base[item.meta.id] != item.meta.version) {
            SyncItem.Live(item.record.withMeta(item.meta.copy(version = item.meta.version + 1, updatedAt = now, deletedAt = now)))
        } else {
            item
        }
    }

    /**
     * SY-35: the local records that were deleted elsewhere and cleaned up while this device was away: synced before,
     * unchanged since ([base]), and in none of the files read ([inFiles]).
     */
    fun cleanedUpElsewhere(local: List<SyncItem>, base: Map<UUID, Int>, inFiles: Set<UUID>): Set<UUID> =
        local.filter { it.meta.id !in inFiles && base[it.meta.id] == it.meta.version }.map { it.meta.id }.toSet()

    /** SY-38: the entries of the device list that are kept, those whose last sync is not older than [keepSince]. */
    fun keptDevices(devices: Map<UUID, Instant>, keepSince: Instant): Map<UUID, Instant> = devices.filterValues { !it.isBefore(keepSince) }

    /** SY-36: whether [now] is more than [tolerance] before the latest sync in [devices]. */
    fun clockBehind(devices: Map<UUID, Instant>, now: Instant, tolerance: java.time.Duration): Boolean =
        devices.values.maxOrNull()?.let { now.isBefore(it.minus(tolerance)) } == true
}
