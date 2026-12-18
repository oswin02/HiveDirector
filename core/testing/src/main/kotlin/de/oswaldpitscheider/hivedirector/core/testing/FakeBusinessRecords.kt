package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessRecords

/** Counts how often the business data was removed (BU-14). */
class FakeBusinessRecords : BusinessRecords {
    var removed = 0

    /** BU-18: business records not synced yet; while true nothing is removed. */
    var unsynced = false

    override suspend fun removeAll(): Boolean {
        if (unsynced) return false
        removed++
        return true
    }
}
