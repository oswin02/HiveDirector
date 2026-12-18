package de.oswaldpitscheider.hivedirector.core.model.sync

import java.util.UUID

/** BU-08: the hours and trips of persons on this device, apart from the sync. */
interface PersonalRecords {
    /**
     * Removes the hours and trips of every person but [keep] from this device only (all of them when null). The
     * folders and the other devices keep them. BU-19: the ones not synced yet stay; returns how many stayed.
     */
    suspend fun removeExcept(keep: UUID?): Int
}
