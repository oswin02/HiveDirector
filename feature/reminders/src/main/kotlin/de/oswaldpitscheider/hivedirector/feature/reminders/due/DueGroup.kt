package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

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

/** The rows of one group, in the order of RM-37. */
data class DueGroupRows(val group: DueGroup, val rows: List<DueRow>)

/** LF-07: the short weekday and the day, e.g. "Wed 11.11." or "Mi. 11.11.". */
fun dueChipDate(date: LocalDate, locale: Locale): String = DateTimeFormatter.ofPattern("EEE d.M.", locale).format(date)
