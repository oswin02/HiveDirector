package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import kotlinx.coroutines.CompletableDeferred

/** A sync folder in memory: one file that several devices can share, like a cloud folder. */
class FakeSyncFolder : SyncFolder {
    /** The content of the sync file; null while there is none. */
    var text: String? = null

    /** True when the folder permission is gone (SY-06). */
    var lost = false

    var reads = 0
        private set
    var writes = 0
        private set

    /** Changes what lands in the file, e.g. to simulate a cloud app that alters it. */
    var onWrite: (String) -> String = { it }

    /** When set, every read waits for it, so a test can hold a sync in the middle. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun read(uri: String): FolderRead {
        reads++
        gate?.await()
        return when {
            lost -> FolderRead.Lost
            text == null -> FolderRead.Missing
            else -> FolderRead.Content(text!!)
        }
    }

    override suspend fun write(uri: String, text: String): Boolean {
        if (lost) return false
        writes++
        this.text = onWrite(text)
        return true
    }

    override suspend fun displayName(uri: String): String? = if (lost) null else "HiveDirector"
}
