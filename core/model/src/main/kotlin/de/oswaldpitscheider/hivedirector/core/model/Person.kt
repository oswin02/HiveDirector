package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** Someone working in the operation, a synced record and not an account (WA-01). */
data class Person(
    override val meta: RecordMeta,
    val name: String,
    /** An inactive person is offered no more but stays on the records. */
    val active: Boolean = true,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
    }
}
