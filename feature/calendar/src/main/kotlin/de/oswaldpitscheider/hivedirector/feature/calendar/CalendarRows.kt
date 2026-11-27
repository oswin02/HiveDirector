package de.oswaldpitscheider.hivedirector.feature.calendar

import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarDots
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarKind
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

/**
 * One line of a day in the calendar (CA-10). What a tap opens (CA-13) is in the ids; a row with [members] is a group (CA-12)
 * whose members are listed when it is opened.
 */
data class CalendarRow(
    /** Unique in the list: the day and the record the row comes from. */
    val key: String,
    val kind: CalendarKind,
    /** The title of an event or task, the colony of an inspection or out-wintering (null without a name, LO-08), the product of a withdrawal, the apiary of a group. */
    val title: String?,
    val time: LocalTime? = null,
    /** The apiary or colony an event is about, the colony or apiary of a task or withdrawal. */
    val subject: String? = null,
    val eventId: UUID? = null,
    val colonyId: UUID? = null,
    val taskId: UUID? = null,
    val treatmentId: UUID? = null,
    val assessmentId: UUID? = null,
    /** RM-40: the year of the in-wintering of an out-wintering. */
    val year: Int? = null,
    /** CA-11: the date an overdue entry was due; null for an entry on its own day. */
    val overdueSince: LocalDate? = null,
    val members: List<CalendarRow> = emptyList(),
) {
    val isGroup: Boolean get() = members.isNotEmpty()
}

/** A day of the month grid (CA-08). */
data class CalendarCell(val date: LocalDate, val dots: CalendarDots)

/** A day of the agenda with its entries (CA-09). */
data class AgendaDay(val date: LocalDate, val rows: List<CalendarRow>)

/** The names the rows show: colonies by their display names (LO-08), live apiaries. */
internal class CalendarNames(val colonies: Map<UUID, String>, val apiaries: Map<UUID, String>)

internal object CalendarRows {
    fun of(entry: CalendarEntry, day: LocalDate, names: CalendarNames): CalendarRow = when (entry) {
        is CalendarEntry.Event -> {
            val event = entry.event
            CalendarRow(
                key = "event/${event.meta.id}/$day",
                kind = CalendarKind.EVENT,
                title = event.title,
                time = event.startTime,
                // A deleted apiary is not in the names: the event shows none (CA-03).
                subject = event.apiaryId?.let(names.apiaries::get) ?: event.colonyId?.let(names.colonies::get),
                eventId = event.meta.id,
                colonyId = null,
            )
        }
        is CalendarEntry.Due -> due(entry, day, names)
    }

    private fun due(entry: CalendarEntry.Due, day: LocalDate, names: CalendarNames): CalendarRow {
        val singles = entry.items.map { single(it, day, names) }
        if (singles.size == 1) return singles.single()
        val first = singles.first()
        return if (entry.kind == CalendarKind.TASK) {
            CalendarRow("group/$day/${first.key}", entry.kind, first.title, subject = entry.apiaryId?.let(names.apiaries::get), members = singles)
        } else {
            CalendarRow("group/$day/${entry.kind}/${entry.apiaryId}", entry.kind, entry.apiaryId?.let(names.apiaries::get), members = singles)
        }
    }

    private fun single(item: DueItem, day: LocalDate, names: CalendarNames): CalendarRow {
        val overdue = item.date.takeIf { it < day }
        return when (item) {
            is DueItem.InspectionDue -> CalendarRow(
                "inspection/${item.colony.meta.id}", CalendarKind.INSPECTION, names.colonies[item.colony.meta.id],
                colonyId = item.colony.meta.id, overdueSince = overdue,
            )
            is DueItem.WithdrawalEnds -> CalendarRow(
                "treatment/${item.treatment.meta.id}", CalendarKind.WITHDRAWAL, item.treatment.product,
                subject = names.colonies[item.treatment.colonyId], colonyId = item.treatment.colonyId, treatmentId = item.treatment.meta.id,
            )
            is DueItem.OutWinteringOpen -> CalendarRow(
                "out-wintering/${item.assessment.meta.id}", CalendarKind.OUT_WINTERING, names.colonies[item.colony.meta.id],
                colonyId = item.colony.meta.id, assessmentId = item.assessment.meta.id, year = item.assessment.year, overdueSince = overdue,
            )
            is DueItem.TaskDue -> CalendarRow(
                "task/${item.task.meta.id}", CalendarKind.TASK, item.task.title,
                subject = item.task.colonyId?.let(names.colonies::get) ?: item.task.apiaryId?.let(names.apiaries::get),
                colonyId = item.task.colonyId, taskId = item.task.meta.id, overdueSince = overdue,
            )
        }
    }
}
