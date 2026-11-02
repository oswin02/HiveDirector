package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [Task]. The done state changes only through marking it done (RM-21). */
data class TaskInput(
    val colonyId: UUID? = null,
    val dueDate: LocalDate,
    val title: String? = null,
    val notes: String? = null,
    val apiaryId: UUID? = null,
    val personId: UUID? = null,
) {
    /** [doneAt] is the stored done state, which an edit keeps (RM-21). */
    fun toEntity(meta: RecordMeta, doneAt: Instant? = null): Validated<Task> = validate {
        val title = required(normalizeText(title), ValidationError.TITLE_MISSING)
        check(colonyId == null || apiaryId == null, ValidationError.COLONY_AND_APIARY) // WA-03
        thenBuild {
            Task(
                meta = meta, colonyId = colonyId, apiaryId = apiaryId, dueDate = dueDate, title = title.value, personId = personId,
                notes = normalizeText(notes), doneAt = doneAt,
            )
        }
    }
}
