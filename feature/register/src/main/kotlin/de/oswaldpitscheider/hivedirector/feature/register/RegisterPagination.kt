package de.oswaldpitscheider.hivedirector.feature.register

/** A table of the register PDF: a title, the column headings and the rows as cells of text. */
internal data class PdfSection(val title: String, val header: List<String>, val rows: List<List<String>>)

/** One line of a page of the register PDF. */
internal sealed interface PdfLine {
    data class Title(val text: String) : PdfLine

    data class Note(val text: String) : PdfLine

    data object Gap : PdfLine

    data class SectionTitle(val text: String) : PdfLine

    data class ColumnHeader(val cells: List<String>) : PdfLine

    data class Row(val cells: List<String>) : PdfLine
}

/** TR-05: spreads the lines of the register over pages of [RegisterPagination.pages]'s `linesPerPage` lines. */
internal object RegisterPagination {

    /**
     * The title and the note open the first page. Every non-empty section follows after a gap; a section that breaks
     * continues on the next page under its column headings again, and its title is never left alone at the bottom.
     */
    fun pages(title: String, note: String, sections: List<PdfSection>, linesPerPage: Int): List<List<PdfLine>> {
        require(linesPerPage >= MIN_LINES) { "A page needs at least $MIN_LINES lines" }
        val pages = mutableListOf<MutableList<PdfLine>>()
        var page = mutableListOf<PdfLine>().also { pages += it }
        fun room() = linesPerPage - page.size
        fun newPage() {
            page = mutableListOf<PdfLine>().also { pages += it }
        }

        page += PdfLine.Title(title)
        page += PdfLine.Note(note)
        sections.filter { it.rows.isNotEmpty() }.forEach { section ->
            // Gap, title, column headings and the first row belong together.
            if (room() < SECTION_START_LINES) newPage() else page += PdfLine.Gap
            page += PdfLine.SectionTitle(section.title)
            page += PdfLine.ColumnHeader(section.header)
            section.rows.forEach { row ->
                if (room() == 0) {
                    newPage()
                    page += PdfLine.ColumnHeader(section.header)
                }
                page += PdfLine.Row(row)
            }
        }
        return pages
    }

    private const val MIN_LINES = 6
    private const val SECTION_START_LINES = 4
}
