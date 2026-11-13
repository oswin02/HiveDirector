package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import java.util.Locale
import java.util.UUID

/** TT-07: the entries of a month or a year as CSV, oldest first, with decimal hours (a dot) for a spreadsheet. */
object TimeCsv {
    /**
     * [header] names the columns date, person, activity, apiary, colony, minutes, hours and notes in the language of
     * the app; the names of persons, apiaries and colonies come from the callers.
     */
    fun of(
        header: List<String>,
        entries: List<TimeEntry>,
        person: (UUID) -> String,
        activity: (ActivityType) -> String,
        apiary: (UUID) -> String,
        colony: (UUID) -> String,
    ): String = buildString {
        appendLine(header.joinToString(",") { field(it) })
        entries.sortedBy { it.date }.forEach { entry ->
            val columns = listOf(
                entry.date.toString(),
                field(person(entry.personId)),
                field(activity(entry.activity)),
                field(entry.apiaryId?.let(apiary).orEmpty()),
                field(entry.colonyId?.let(colony).orEmpty()),
                entry.durationMinutes.toString(),
                String.format(Locale.ROOT, "%.2f", entry.durationMinutes / 60.0),
                field(entry.notes.orEmpty()),
            )
            appendLine(columns.joinToString(","))
        }
    }

    /** Quotes text with a comma, a quote or a line break; a spreadsheet would run text that starts like a formula, so it gets a '. */
    private fun field(text: String): String {
        val safe = if (text.isNotEmpty() && text[0] in FORMULA_START) "'$text" else text
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    private val FORMULA_START = charArrayOf('=', '+', '-', '@', '\t', '\r')
}
