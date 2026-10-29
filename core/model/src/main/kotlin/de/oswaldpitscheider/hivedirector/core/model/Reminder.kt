package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** A reminder created by the user. Due dates of inspections and withdrawal ends are calculated, not stored here. */
data class Reminder(
    override val meta: RecordMeta,
    /** Hard reference: the parent; null for a general reminder. */
    val colonyId: UUID? = null,
    val dueDate: LocalDate,
    val title: String,
    val notes: String? = null,
    val doneAt: Instant? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}
