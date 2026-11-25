package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [TimeEntry] (TT-01, TT-02). The person is the device's person, given when saving. */
data class TimeEntryInput(
    val date: LocalDate,
    /** Hours and minutes of the form as whole minutes; null when nothing was entered. */
    val minutes: Int? = null,
    val activity: ActivityType? = null,
    val apiaryId: UUID? = null,
    val colonyId: UUID? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, personId: UUID, today: LocalDate, createdBy: UUID? = null): Validated<TimeEntry> = validate {
        val activity = required(activity, ValidationError.ACTIVITY_MISSING)
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(minutes != null && minutes in 1..TimeEntry.MAX_MINUTES, ValidationError.DURATION_OUT_OF_RANGE)
        check(apiaryId == null || colonyId == null, ValidationError.TOO_MANY_SUBJECTS)
        thenBuild {
            TimeEntry(
                meta = meta,
                personId = personId,
                date = date,
                durationMinutes = checkNotNull(minutes),
                activity = activity.value,
                apiaryId = apiaryId,
                colonyId = colonyId,
                notes = normalizeText(notes),
                createdBy = createdBy,
            )
        }
    }
}
