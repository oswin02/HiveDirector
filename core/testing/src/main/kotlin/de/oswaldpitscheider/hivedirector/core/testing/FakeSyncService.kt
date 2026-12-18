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

    /** AT-14: attachments (by record id) outside the loading period. */
    val onRequest = mutableSetOf<java.util.UUID>()

    /** AT-14: what a tap on an attachment does; the test puts the file where it belongs. */
    var loader: (de.oswaldpitscheider.hivedirector.core.model.Attachment) -> Boolean = { true }

    override suspend fun loadsOnRequest(attachment: de.oswaldpitscheider.hivedirector.core.model.Attachment) = attachment.meta.id in onRequest

    override suspend fun loadAttachment(attachment: de.oswaldpitscheider.hivedirector.core.model.Attachment) = loader(attachment)

    override fun requestSync() {
        requests++
    }

    /** SY-34: how often the rebuild of a damaged file was asked for. */
    var rebuilds = 0
        private set

    override fun rebuildDamagedFile() {
        rebuilds++
    }

    /** BU-18: how often a block ran while no sync ran. */
    var exclusiveRuns = 0
        private set

    override suspend fun <T> exclusive(block: suspend () -> T): T {
        exclusiveRuns++
        return block()
    }
}
