package de.oswaldpitscheider.hivedirector.core.model.sync

import kotlinx.coroutines.flow.Flow

/** AT-10: what the sync screen shows about the attachments of this device. */
data class AttachmentStatus(
    /** Live attachments. */
    val count: Int,
    /** Space the files on this device use. */
    val bytes: Long,
    /** Files inside the loading period that attachments name and this device does not have (AT-05). */
    val toLoad: Int,
    /** Files that were loaded but did not match their hash (AT-06). */
    val damaged: Int,
    /** AT-10, AT-14: files outside the period that this device does not have; they load on a tap. */
    val onRequest: Int = 0,
) {
    companion object {
        val NONE = AttachmentStatus(count = 0, bytes = 0, toLoad = 0, damaged = 0)
    }
}

/** The status of the attachments, renewed when attachments change and when a sync ends. */
interface AttachmentOverview {
    val status: Flow<AttachmentStatus>
}
