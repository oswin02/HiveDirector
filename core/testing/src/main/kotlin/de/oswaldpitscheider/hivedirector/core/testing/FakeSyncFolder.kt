package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.sync.ConflictCopies
import de.oswaldpitscheider.hivedirector.core.model.sync.ConflictCopy
import de.oswaldpitscheider.hivedirector.core.model.sync.FolderRead
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFolder
import kotlinx.coroutines.CompletableDeferred

/**
 * A sync folder in memory: one file per area that several devices can share, like a cloud folder. The folder's URI
 * does not matter; the area names the file (BU-04).
 */
class FakeSyncFolder : SyncFolder {
    private val files = mutableMapOf<SyncArea, String>()

    /** The conflict copies of the cloud app (SY-26): file name to unpacked text. */
    val copies = sortedMapOf<String, String>()

    /** SY-27: copies the folder refuses to delete, and the names deleted so far. */
    val undeletable = mutableSetOf<String>()
    val deleted = mutableListOf<String>()

    /** The names of the conflict copies read, in order. */
    val readCopies = mutableListOf<String>()

    /** The content of the beekeeping sync file; null while there is none. */
    var text: String?
        get() = files[SyncArea.Bees]
        set(value) = put(SyncArea.Bees, value)

    /** True when the folder permission is gone (SY-06), for every area. */
    var lost = false

    /** The areas whose folder permission is gone (SY-06, BU-06). */
    val lostAreas = mutableSetOf<SyncArea>()

    var reads = 0
        private set
    var writes = 0
        private set

    /** The areas read and written, in order, e.g. to see that an unchanged year file is not touched (SY-24). */
    val readAreas = mutableListOf<SyncArea>()
    val writtenAreas = mutableListOf<SyncArea>()

    /** SY-30: areas whose file cannot be written although the folder can be read. */
    val refusedWrites = mutableSetOf<SyncArea>()

    /** SY-32: thrown by the reads of an area, like a provider that fails in an unexpected way. */
    val failures = mutableMapOf<SyncArea, RuntimeException>()

    /** Changes what lands in the file, e.g. to simulate a cloud app that alters it. */
    var onWrite: (String) -> String = { it }

    /** When set, every read waits for it, so a test can hold a sync in the middle. */
    var gate: CompletableDeferred<Unit>? = null

    fun text(area: SyncArea): String? = files[area]

    fun put(area: SyncArea, text: String?) {
        if (text == null) files.remove(area) else files[area] = text
    }

    private fun isLost(area: SyncArea) = lost || area in lostAreas

    override suspend fun read(uri: String, area: SyncArea): FolderRead {
        reads++
        readAreas += area
        gate?.await()
        failures[area]?.let { throw it }
        return when {
            isLost(area) -> FolderRead.Lost
            files[area] == null -> FolderRead.Missing
            else -> FolderRead.Content(files.getValue(area))
        }
    }

    override suspend fun write(uri: String, text: String, area: SyncArea): Boolean {
        if (isLost(area) || area in refusedWrites) return false
        writes++
        writtenAreas += area
        files[area] = onWrite(text)
        return true
    }

    override suspend fun exists(uri: String, area: SyncArea): Boolean? = if (isLost(area)) null else files[area] != null

    override suspend fun stamp(uri: String, area: SyncArea): String? =
        files[area]?.takeIf { !isLost(area) }?.let { "${it.length}:${Sha256.hex(it.encodeToByteArray())}" }

    override suspend fun conflictCopies(uri: String): List<ConflictCopy>? =
        if (lost) null else copies.entries.filter { ConflictCopies.matches(it.key) }.map { (name, text) -> ConflictCopy(name, Sha256.hex(text.encodeToByteArray())) }.sortedBy { it.name }

    override suspend fun readCopy(uri: String, name: String): FolderRead {
        readCopies += name
        return when {
            lost -> FolderRead.Lost
            copies[name] == null -> FolderRead.Missing
            else -> FolderRead.Content(copies.getValue(name))
        }
    }

    override suspend fun deleteCopy(uri: String, name: String): Boolean? = when {
        lost -> null
        name in undeletable -> false
        else -> { copies.remove(name); deleted += name; true }
    }

    override suspend fun displayName(uri: String): String? = if (lost) null else "HiveDirector"
}
