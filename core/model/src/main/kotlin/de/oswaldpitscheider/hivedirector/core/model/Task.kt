package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * Something to do by a date (WA-03, ADR 0035): for a colony, an apiary or neither. Due dates of inspections and
 * withdrawal ends are calculated, not stored here.
 */
data class Task(
    override val meta: RecordMeta,
    /** Hard reference: the parent; null for a task without a colony. */
    val colonyId: UUID? = null,
    val dueDate: LocalDate,
    val title: String,
    val notes: String? = null,
    val doneAt: Instant? = null,
    /** Soft reference: the apiary the task is about; never together with [colonyId]. */
    val apiaryId: UUID? = null,
    /** Soft reference: the person in charge, or null for anyone. */
    val personId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}

/** What a task is about (WA-03, ADR 0064): a task names at most one subject. */
sealed interface TaskSubject {
    val id: UUID

    /** Whether [task] is about this subject. */
    fun of(task: Task): Boolean

    data class Colony(override val id: UUID) : TaskSubject {
        override fun of(task: Task) = task.colonyId == id
    }

    data class Apiary(override val id: UUID) : TaskSubject {
        override fun of(task: Task) = task.apiaryId == id
    }
}
