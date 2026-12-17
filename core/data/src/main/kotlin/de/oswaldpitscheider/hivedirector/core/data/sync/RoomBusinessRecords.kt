package de.oswaldpitscheider.hivedirector.core.data.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessRecords
import javax.inject.Inject

class RoomBusinessRecords @Inject constructor(private val store: RoomSyncStore) : BusinessRecords {
    override suspend fun removeAll(): Boolean = store.removeBusinessRecords()
}
