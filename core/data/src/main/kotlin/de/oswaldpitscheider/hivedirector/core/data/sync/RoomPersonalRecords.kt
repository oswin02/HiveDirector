package de.oswaldpitscheider.hivedirector.core.data.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.PersonalRecords
import java.util.UUID
import javax.inject.Inject

class RoomPersonalRecords @Inject constructor(private val store: RoomSyncStore) : PersonalRecords {
    override suspend fun removeExcept(keep: UUID?): Int = store.removePersonalRecordsExcept(keep)
}
