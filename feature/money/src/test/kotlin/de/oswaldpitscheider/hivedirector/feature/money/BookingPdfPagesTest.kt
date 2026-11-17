package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// MO-09, MO-10: the lines of the PDF report. The drawing needs a device, as Robolectric cannot write PDF files.
class BookingPdfPagesTest {

    private val header = listOf("Month", "Category", "Income", "Expenses")
    private fun rows(count: Int) = List(count) { listOf("2026-10", "Material", "", "%d.00".format(it + 1)) }
    private fun pages(rows: Int, perPage: Int = 12) =
        BookingPdfPages.of("Income and expenses", "2026-10-01 to 2026-12-31", "No invoices", header, rows(rows), listOf("Income: 10.00", "Expenses: 4.00", "Result: 6.00"), perPage)

    @Test
    fun `MO-09 MO-10 the first page has the title, the period and the line that the app writes no invoices`() {
        val first = pages(2).first()

        assertEquals(PdfLine.Title("Income and expenses"), first[0])
        assertEquals(PdfLine.Note("2026-10-01 to 2026-12-31"), first[1])
        assertEquals(PdfLine.Note("No invoices"), first[2])
    }

    @Test
    fun `MO-09 every page repeats the column header and no page is longer than allowed`() {
        val pages = pages(40)

        assertTrue(pages.size > 1)
        pages.forEach { page ->
            assertTrue(page.size <= 12, "page has ${page.size} lines")
            assertEquals(1, page.count { it is PdfLine.ColumnHeader })
        }
        assertEquals(40, pages.sumOf { page -> page.count { it is PdfLine.Row } })
    }

    @Test
    fun `MO-09 the income, the expenses and the result follow the last row`() {
        val last = pages(2).last()

        assertEquals(listOf(PdfLine.Note("Income: 10.00"), PdfLine.Note("Expenses: 4.00"), PdfLine.Note("Result: 6.00")), last.takeLast(3))
    }

    @Test
    fun `MO-09 an empty period still has a page with the title and the totals`() {
        val pages = pages(0)

        assertEquals(1, pages.size)
        assertEquals(PdfLine.Title("Income and expenses"), pages.single().first())
        assertEquals(PdfLine.Note("Result: 6.00"), pages.single().last())
    }
}
