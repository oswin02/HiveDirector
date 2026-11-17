package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.model.calculation.ReportPages
import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine

/** MO-09, MO-10: the lines of each page of the PDF report, so the layout is tested without a device. */
internal object BookingPdfPages {
    /** Lines the first page spends on title, period, note and gap, and the column header every page repeats. */
    private const val FIRST_PAGE_EXTRA = 4
    private const val HEADER = 1

    fun of(title: String, period: String, note: String, header: List<String>, rows: List<List<String>>, totals: List<String>, perPage: Int): List<List<PdfLine>> {
        val chunks = ReportPages.of(rows, perPage - HEADER - FIRST_PAGE_EXTRA)
        val pages = chunks.mapIndexed { index, chunk ->
            buildList {
                if (index == 0) {
                    add(PdfLine.Title(title))
                    add(PdfLine.Note(period))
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
