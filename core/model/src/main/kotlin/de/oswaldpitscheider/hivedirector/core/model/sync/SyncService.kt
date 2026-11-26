package de.oswaldpitscheider.hivedirector.core.model.sync

import kotlinx.coroutines.flow.StateFlow

/** Runs syncs one at a time and tells their state (SY-05, SY-12). */
interface SyncService {
    val status: StateFlow<SyncStatus>

    /** The state of the last run per connected folder: the beekeeping folder and the person folders (BU-06). */
    val folderStates: StateFlow<Map<SyncArea, SyncStatus>>

    /** Starts a sync, or schedules exactly one more when one is running (SY-05). */
    fun requestSync()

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
}
