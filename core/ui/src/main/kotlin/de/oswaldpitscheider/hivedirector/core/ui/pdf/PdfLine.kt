package de.oswaldpitscheider.hivedirector.core.ui.pdf

/** One line of a page of a text report as PDF (TR-05, VL-08). */
sealed interface PdfLine {
    data class Title(val text: String) : PdfLine

    data class Note(val text: String) : PdfLine

    data object Gap : PdfLine

    data class SectionTitle(val text: String) : PdfLine

    data class ColumnHeader(val cells: List<String>) : PdfLine

    data class Row(val cells: List<String>) : PdfLine
}
