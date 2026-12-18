package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.PersonalRecords
import java.util.UUID

/** Notes which persons' hours and trips were asked to be kept (BU-08). */
class FakePersonalRecords : PersonalRecords {
    val removed = mutableListOf<UUID?>()

    /** BU-19: how many records a removal keeps because they are not synced yet. */
    var unsynced = 0

    override suspend fun removeExcept(keep: UUID?): Int {
        removed += keep
        return unsynced
    }
}
