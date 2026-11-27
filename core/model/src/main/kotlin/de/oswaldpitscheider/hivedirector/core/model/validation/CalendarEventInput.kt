package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Raw form values of a [CalendarEvent] (CA-01). */
data class CalendarEventInput(
    val title: String? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val apiaryId: UUID? = null,
    val colonyId: UUID? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta): Validated<CalendarEvent> = validate {
        val title = required(normalizeText(title), ValidationError.TITLE_MISSING)
        check((normalizeText(this@CalendarEventInput.title)?.length ?: 0) <= CalendarEvent.TITLE_MAX_LENGTH, ValidationError.EVENT_TITLE_TOO_LONG)
        check(endDate == null || !endDate.isBefore(startDate), ValidationError.END_BEFORE_START)
        check(endDate == null || endDate.isBefore(startDate) || ChronoUnit.DAYS.between(startDate, endDate) <= CalendarEvent.MAX_SPAN_DAYS, ValidationError.EVENT_TOO_LONG)
        check(apiaryId == null || colonyId == null, ValidationError.TOO_MANY_SUBJECTS)
        thenBuild { CalendarEvent(meta, title.value, startDate, endDate, startTime, apiaryId, colonyId, normalizeText(notes)) }
    }

    companion object {
        /** CA-02: a new event starts on [day]. */
        fun new(day: LocalDate) = CalendarEventInput(startDate = day)
    }
}
