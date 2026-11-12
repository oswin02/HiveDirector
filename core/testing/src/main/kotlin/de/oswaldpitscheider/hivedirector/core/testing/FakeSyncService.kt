package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import kotlinx.coroutines.flow.MutableStateFlow

/** Counts sync requests; the status is set by the test. */
class FakeSyncService : SyncService {
    override val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)

    override val folderStates = MutableStateFlow<Map<SyncArea, SyncStatus>>(emptyMap())

    var requests = 0
        private set

    override fun requestSync() {
        requests++
    }
}
