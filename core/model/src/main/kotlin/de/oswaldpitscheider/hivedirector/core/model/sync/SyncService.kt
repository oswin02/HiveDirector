package de.oswaldpitscheider.hivedirector.core.model.sync

import kotlinx.coroutines.flow.StateFlow

/** Runs syncs one at a time and tells their state (SY-05, SY-12). */
interface SyncService {
    val status: StateFlow<SyncStatus>

    /** The state of the last run per connected folder: the beekeeping folder and the person folders (BU-06). */
    val folderStates: StateFlow<Map<SyncArea, SyncStatus>>

    /** Starts a sync, or schedules exactly one more when one is running (SY-05). */
    fun requestSync()

    /** SY-34: starts a sync that replaces a damaged beekeeping file (SY-07) with one written from this device's records. */
    fun rebuildDamagedFile()

    /** BU-18, BU-19: runs [block] while no sync runs; a sync requested meanwhile waits for it. */
    suspend fun <T> exclusive(block: suspend () -> T): T

    /** AT-14, ADR 0096: whether a sync leaves the file of [attachment] unloaded because it lies outside the loading period. */
    suspend fun loadsOnRequest(attachment: de.oswaldpitscheider.hivedirector.core.model.Attachment): Boolean

    /** AT-14: loads the one file of [attachment] from its folder; false when it did not arrive or does not match its hash. */
    suspend fun loadAttachment(attachment: de.oswaldpitscheider.hivedirector.core.model.Attachment): Boolean
}

sealed interface SyncStatus {
    data object Idle : SyncStatus

    data object Running : SyncStatus

    data class Failed(val error: SyncError) : SyncStatus
}

enum class SyncError {
    /** SY-06: folder permission gone or folder moved. Local data unchanged. */
    CONNECTION_LOST,

    /** SY-07: not a HiveDirector file or broken. Nothing written. */
    FILE_DAMAGED,

    /** SY-08: written by a newer app version. Nothing written. */
    UPDATE_NEEDED,

    /** SY-32: an unexpected error stopped the run. The changes of this device stay unsynced; the next sync tries again. */
    INTERRUPTED,
}
