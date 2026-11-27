package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import java.util.UUID

/** CA-08: the kinds of entries in the order of their dots; each has a colour of its own. */
enum class CalendarKind { EVENT, INSPECTION, WITHDRAWAL, OUT_WINTERING, TASK }

/** One row of a day in the calendar (CA-10, CA-12). */
sealed interface CalendarEntry {
    val kind: CalendarKind

    /** An event takes place on [day], one of its days (CA-10). */
    data class Event(val event: CalendarEvent, val day: LocalDate, val apiaryId: UUID?) : CalendarEntry {
        override val kind: CalendarKind get() = CalendarKind.EVENT
    }

    /**
     * Due items of one [kind] shown on one day: one item, or those of one apiary (LO-09) or one group of tasks (WA-17).
     * [overdue]: an item is due before the day it is shown on (CA-11).
     */
    data class Due(override val kind: CalendarKind, val items: List<DueItem>, val apiaryId: UUID?, val overdue: Boolean) : CalendarEntry
}

/** CA-08: the dots of a day. */
data class CalendarDots(val kinds: List<CalendarKind>, val more: Boolean)

/**
 * CA-10 to CA-14: what the calendar shows on which day. The due items come from [DueItems], so the calendar and the due
 * overview agree; the calendar stores nothing but the events.
 */
object CalendarDays {
    /** CA-09: the agenda looks 365 days ahead. */
    const val AGENDA_DAYS = 365L

    /** The most dots a day shows. */
    const val MAX_DOTS = 3

    fun agendaRange(today: LocalDate): ClosedRange<LocalDate> = today..today.plusDays(AGENDA_DAYS)

    /**
     * The entries of each day of [range] that has any, by date. [due] is in the order of the due overview (by date, kind and
     * name); [apiaryOf] says where each colony stands; with [apiaryId] only what belongs to that apiary and the events of no
     * apiary and no colony stay (CA-14).
     */
    fun entries(
        range: ClosedRange<LocalDate>,
        events: List<CalendarEvent>,
        due: List<DueItem>,
        apiaryOf: Map<UUID, UUID>,
        today: LocalDate,
        apiaryId: UUID? = null,
    ): Map<LocalDate, List<CalendarEntry>> {
        val byDay = HashMap<LocalDate, MutableList<CalendarEntry>>()
        eventsByDay(range, events, apiaryOf, apiaryId, byDay)
        dueByDay(range, due, apiaryOf, today, apiaryId).forEach { (day, entries) -> byDay.getOrPut(day) { mutableListOf() }.addAll(entries) }
        return byDay.toSortedMap().mapValues { (_, entries) -> entries.sortedWith(EVENTS_FIRST) }
    }

    /** CA-08: up to three kinds, in the order of [CalendarKind], and whether there are more. */
    fun dots(entries: List<CalendarEntry>): CalendarDots {
        val kinds = entries.map { it.kind }.distinct().sorted()
        return CalendarDots(kinds.take(MAX_DOTS), kinds.size > MAX_DOTS)
    }

    private fun eventsByDay(
        range: ClosedRange<LocalDate>,
        events: List<CalendarEvent>,
        apiaryOf: Map<UUID, UUID>,
        filter: UUID?,
        into: MutableMap<LocalDate, MutableList<CalendarEntry>>,
    ) {
        for (event in events) {
            val apiary = event.apiaryId ?: event.colonyId?.let(apiaryOf::get)
            // CA-14: an event of no apiary and no colony is always shown.
            if (filter != null && (event.apiaryId != null || event.colonyId != null) && apiary != filter) continue
            var day = maxOf(event.startDate, range.start)
            val last = minOf(event.lastDate, range.endInclusive)
            while (!day.isAfter(last)) {
                into.getOrPut(day) { mutableListOf() }.add(CalendarEntry.Event(event, day, apiary))
                day = day.plusDays(1)
            }
        }
    }

    /** CA-10, CA-11: the due items on their days, overdue ones on [today]; grouped per day like the due overview (CA-12). */
    private fun dueByDay(
        range: ClosedRange<LocalDate>,
        due: List<DueItem>,
        apiaryOf: Map<UUID, UUID>,
        today: LocalDate,
        filter: UUID?,
    ): Map<LocalDate, List<CalendarEntry>> {
        val shown = due.mapNotNull { item ->
            val day = when {
                item.date >= today -> item.date
                // An ended withdrawal period is no longer shown.
                item is DueItem.WithdrawalEnds -> return@mapNotNull null
                else -> today
            }
            if (day !in range || (filter != null && item.apiary(apiaryOf) != filter)) null else day to item
        }
        return shown.groupBy({ it.first }, { it.second }).mapValues { (day, items) -> group(day, items, apiaryOf) }
    }

    /** LO-09, WA-17: items of one kind at one apiary, and tasks with one key, are one row where the first of them stands. */
    private fun group(day: LocalDate, items: List<DueItem>, apiaryOf: Map<UUID, UUID>): List<CalendarEntry> {
        val byApiary = items.filter { it.kind in APIARY_KINDS }.groupBy { it.kind to it.apiary(apiaryOf) }.values
        val byTask = TaskGroups.groupBy(items.filterIsInstance<DueItem.TaskDue>()) { TaskGroups.key(it.task, apiaryOf, ZoneOffset.UTC) }
        val partners: Map<DueItem, List<DueItem>> = (byApiary + byTask).filter { it.size > 1 }.flatMap { members -> members.map { it to members } }.toMap()
        val shown = mutableSetOf<List<DueItem>>()
        return items.mapNotNull { item ->
            val members = partners[item] ?: listOf(item)
            if (members.size > 1 && !shown.add(members)) return@mapNotNull null
            CalendarEntry.Due(item.kind, members, item.apiary(apiaryOf), overdue = members.any { it.date < day })
        }
    }

    private val EVENTS_FIRST: Comparator<CalendarEntry> = Comparator { a, b ->
        when {
            a is CalendarEntry.Event && b is CalendarEntry.Event -> EVENT_ORDER.compare(a.event, b.event)
            a is CalendarEntry.Event -> -1
            b is CalendarEntry.Event -> 1
            else -> 0
        }
    }

    /** CA-12: events with a start time by time, then those without by title. */
    private val EVENT_ORDER: Comparator<CalendarEvent> =
        compareBy<CalendarEvent> { it.startTime == null }.thenBy(nullsLast()) { it.startTime }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }

    private val APIARY_KINDS = setOf(CalendarKind.INSPECTION, CalendarKind.OUT_WINTERING, CalendarKind.WITHDRAWAL)

    private val DueItem.kind: CalendarKind
        get() = when (this) {
            is DueItem.InspectionDue -> CalendarKind.INSPECTION
            is DueItem.WithdrawalEnds -> CalendarKind.WITHDRAWAL
            is DueItem.OutWinteringOpen -> CalendarKind.OUT_WINTERING
            is DueItem.TaskDue -> CalendarKind.TASK
        }

    /** LO-09, LO-10: the apiary of the colony, or of a task about an apiary. */
    private fun DueItem.apiary(apiaryOf: Map<UUID, UUID>): UUID? = when (this) {
        is DueItem.TaskDue -> task.apiaryId ?: task.colonyId?.let(apiaryOf::get)
        is DueItem.WithdrawalEnds -> treatment.colonyId.let(apiaryOf::get)
        else -> colony?.meta?.id?.let(apiaryOf::get)
    }
}

/** CA-07, CA-08: the weeks of a month. */
object CalendarMonth {
    /** The weeks that show [month], Monday first, from the Monday on or before its first day to the Sunday on or after its last. */
    fun weeks(month: YearMonth): List<List<LocalDate>> {
        val first = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val last = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val days = generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
        return days.chunked(7)
    }
}
