package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

/** LF-06: the groups of the due overview, in the order they are shown; LF-07: the colour of their date chips. */
enum class DueGroup(val tone: NoteTone) {
    OVERDUE(NoteTone.ERROR),
    THIS_WEEK(NoteTone.PRIMARY),
    LATER(NoteTone.NEUTRAL),
    ;

    companion object {
        /** Today and the 6 days after it are this week. */
        private const val WEEK_DAYS = 6

        fun of(date: LocalDate, today: LocalDate): DueGroup {
            val days = ChronoUnit.DAYS.between(today, date)
            return when {
                days < 0 -> OVERDUE
                days <= WEEK_DAYS -> THIS_WEEK
                else -> LATER
            }
        }
    }
}

/** What a group shows, in the order of RM-37 (LO-09). */
sealed interface DueEntry {
    val key: String
    val date: LocalDate
    val rows: List<DueRow>

    data class Single(val row: DueRow) : DueEntry {
        override val key: String get() = row.key
        override val date: LocalDate get() = row.date
        override val rows: List<DueRow> get() = listOf(row)
    }

    /**
     * LO-09: the items of one [kind] (inspections, open out-winterings, ends of withdrawal periods) due at one apiary in
     * one group; [apiaryName] null for colonies without an apiary.
     */
    data class ApiaryItems(
        val group: DueGroup,
        val kind: DueKind,
        val apiaryId: UUID?,
        val apiaryName: String?,
        override val rows: List<DueRow>,
        val expanded: Boolean = false,
    ) : DueEntry {
        override val key: String get() = "apiary/$group/$kind/$apiaryId"
        override val date: LocalDate get() = rows.minOf { it.date }
    }

    /** WA-17: open tasks for several colonies of one apiary with the same title, due date and person, in one row. */
    data class Tasks(
        val group: DueGroup,
        val title: String,
        val apiaryName: String?,
        override val rows: List<DueRow>,
        val expanded: Boolean = false,
    ) : DueEntry {
        override val key: String get() = "tasks/$group/${rows.first().key}"
        override val date: LocalDate get() = rows.first().date
    }
}

/** The entries of one group; [rows] are all its items one by one, [count] how many there are (LO-09). */
data class DueGroupRows(val group: DueGroup, val entries: List<DueEntry>) {
    val rows: List<DueRow> get() = entries.flatMap { it.rows }
    val count: Int get() = rows.size
}

/** LF-07: the short weekday and the day, e.g. "Wed 11.11." or "Mi. 11.11.". */
fun dueChipDate(date: LocalDate, locale: Locale): String = DateTimeFormatter.ofPattern("EEE d.M.", locale).format(date)
