package de.oswaldpitscheider.hivedirector.core.data.sync

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AT-16: adding an attachment (file, then record) and the cleanup of a sync (AT-08) wait for each other, so the cleanup
 * never sees a new file before its record.
 */
@Singleton
class AttachmentLock @Inject constructor() {
    private val mutex = Mutex()

    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }
}
