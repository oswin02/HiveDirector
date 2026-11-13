package de.oswaldpitscheider.hivedirector.feature.logbook

import de.oswaldpitscheider.hivedirector.core.model.calculation.ReportPages

/** A line of a page of the PDF. */
internal sealed interface PdfLine {
    data class Title(val text: String) : PdfLine

    data class Note(val text: String) : PdfLine

    data object Gap : PdfLine

    data class ColumnHeader(val cells: List<String>) : PdfLine

    data class Row(val cells: List<String>) : PdfLine
}

/** VL-08, VL-09: the lines of each page of the PDF, so the layout is tested without a device. */
internal object TripPdfPages {
    /** Lines the first page spends on title, note and gap, and the column header every page repeats. */
    private const val FIRST_PAGE_EXTRA = 3
    private const val HEADER = 1

    fun of(title: String, note: String, header: List<String>, rows: List<List<String>>, totals: List<String>, perPage: Int): List<List<PdfLine>> {
        val chunks = ReportPages.of(rows, perPage - HEADER - FIRST_PAGE_EXTRA)
        val pages = chunks.mapIndexed { index, chunk ->
            buildList {
                if (index == 0) {
                    add(PdfLine.Title(title))
                    add(PdfLine.Note(note))
                    add(PdfLine.Gap)
                }
                add(PdfLine.ColumnHeader(header))
                chunk.forEach { add(PdfLine.Row(it)) }
            }
        }.toMutableList()
        val tail = listOf<PdfLine>(PdfLine.Gap) + totals.map { PdfLine.Note(it) }
        if (pages.last().size + tail.size <= perPage) pages[pages.lastIndex] = pages.last() + tail else pages += listOf(tail.drop(1))
        return pages
    }
}
