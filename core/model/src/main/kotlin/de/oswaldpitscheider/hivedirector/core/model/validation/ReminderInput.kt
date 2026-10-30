package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [Reminder]. */
data class ReminderInput(
    val colonyId: UUID? = null,
    val dueDate: LocalDate,
    val title: String? = null,
    val notes: String? = null,
    val doneAt: Instant? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<Reminder> = validate {
        val title = required(normalizeText(title), ValidationError.TITLE_MISSING)
        thenBuild {
            Reminder(meta = meta, colonyId = colonyId, dueDate = dueDate, title = title.value, notes = normalizeText(notes), doneAt = doneAt)
        }
    }
}
