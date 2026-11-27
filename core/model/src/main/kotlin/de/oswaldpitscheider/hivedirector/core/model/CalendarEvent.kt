package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

/**
 * CA-01: a date of the operation that is no task, e.g. a meeting or a migration (CA-04). Due items are calculated and shown beside it,
 * not stored as events (CA-10).
 */
data class CalendarEvent(
    override val meta: RecordMeta,
    val title: String,
    val startDate: LocalDate,
    /** Not before [startDate], at most [MAX_SPAN_DAYS] after it; null for a single day. */
    val endDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    /** Soft reference: the apiary the event is about. An event names at most one of apiary and colony. */
    val apiaryId: UUID? = null,
    /** Hard reference: the parent (CA-03). */
    val colonyId: UUID? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId

    /** The last day of the event. */
    val lastDate: LocalDate get() = endDate ?: startDate

    /** Whether the event takes place on [day] (CA-10). */
    fun isOn(day: LocalDate): Boolean = !day.isBefore(startDate) && !day.isAfter(lastDate)

    companion object {
        const val TITLE_MAX_LENGTH = 60
        const val MAX_SPAN_DAYS = 366L
    }
}
