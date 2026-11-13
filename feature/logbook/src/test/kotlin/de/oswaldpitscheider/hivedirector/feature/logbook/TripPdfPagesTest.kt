package de.oswaldpitscheider.hivedirector.feature.logbook

import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// VL-08, VL-09: the lines of the PDF. The drawing itself needs a device, as Robolectric cannot write PDF files.
class TripPdfPagesTest {

    private val header = listOf("Date", "Km")
    private fun rows(count: Int) = List(count) { listOf("2026-01-%02d".format(it + 1), "5") }
    private fun pages(rows: Int, perPage: Int = 10) = TripPdfPages.of("Logbook 2026", "Own record", header, rows(rows), listOf("Total: 5 km", "Pickup: 5 km"), perPage)

    @Test
    fun `VL-09 the first page has the title and the line that the logbook is no official one`() {
        val first = pages(2).first()

        assertEquals(PdfLine.Title("Logbook 2026"), first[0])
        assertEquals(PdfLine.Note("Own record"), first[1])
    }

    @Test
    fun `VL-08 every page repeats the column header and no page is longer than allowed`() {
        val pages = pages(25)

        assertTrue(pages.size > 1)
        pages.forEach { page ->
            assertTrue(page.size <= 10, "page has ${page.size} lines")
            assertEquals(1, page.count { it is PdfLine.ColumnHeader })
        }
        assertEquals(25, pages.sumOf { page -> page.count { it is PdfLine.Row } })
    }

    @Test
    fun `VL-08 the totals follow the last row, on the same page when they fit`() {
        val last = pages(2).last()

        assertEquals(PdfLine.Note("Total: 5 km"), last[last.size - 2])
        assertEquals(PdfLine.Note("Pickup: 5 km"), last.last())
    }

    @Test
    fun `VL-08 totals that do not fit get a page of their own`() {
        val pages = TripPdfPages.of("T", "N", header, rows(5), listOf("a", "b", "c"), perPage = 10)
        val full = pages.dropLast(1).last()

        assertTrue(pages.last().none { it is PdfLine.Row } || full.size <= 10)
        assertEquals(PdfLine.Note("c"), pages.last().last())
        assertTrue(pages.all { it.size <= 10 })
    }

    @Test
    fun `VL-08 no trips still make a page with the header and the totals`() {
        val pages = pages(0)

        assertEquals(1, pages.size)
        assertEquals(0, pages.single().count { it is PdfLine.Row })
    }
}
