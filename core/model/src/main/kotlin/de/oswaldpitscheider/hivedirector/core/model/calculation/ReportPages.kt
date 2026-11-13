package de.oswaldpitscheider.hivedirector.core.model.calculation

/** VL-08: splits the rows of a report over pages; an empty report still has one page. */
object ReportPages {
    fun <T> of(rows: List<T>, perPage: Int): List<List<T>> = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(perPage)
}
