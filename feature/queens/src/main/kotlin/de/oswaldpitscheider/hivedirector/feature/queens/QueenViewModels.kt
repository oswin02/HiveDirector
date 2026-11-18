package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import java.util.UUID

/** A queen as she is named in a list or a picker: her stud-book number and her year (QN-01). */
data class QueenOption(val id: UUID, val year: Int?, val number: String?, val line: String? = null) {
    val colour: QueenColour? get() = QueenColour.forYear(year)
}

internal fun Queen.option() = QueenOption(meta.id, year, studbookNumber, line)

/** HM-26: a year to pick, with its marking colour (HM-23). */
data class QueenYearOption(val year: Int, val colour: QueenColour?)

/** Number of past years offered besides the current one; queens rarely live longer. */
private const val YEARS_BACK = 6

/** HM-26: the current year back to [YEARS_BACK] years ago, newest first, plus an older [stored] year. */
internal fun queenYearOptions(thisYear: Int, stored: Int?): List<QueenYearOption> {
    val recent = (thisYear downTo thisYear - YEARS_BACK).toList()
    val years = if (stored != null && stored !in recent) recent + stored else recent
    return years.map { QueenYearOption(it, QueenColour.forYear(it)) }
}
