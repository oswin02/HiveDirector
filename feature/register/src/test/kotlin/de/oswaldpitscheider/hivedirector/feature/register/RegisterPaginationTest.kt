package de.oswaldpitscheider.hivedirector.feature.register

import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// TR-05: how the lines of the register fill the pages of the PDF.
class RegisterPaginationTest {

    private fun section(title: String, rows: Int) = PdfSection(title, header = listOf("A", "B"), rows = (1..rows).map { listOf("$title $it", "x") })

    private fun kinds(page: List<PdfLine>) = page.map { it::class.simpleName }

    @Test
    fun `TR-05 a short register fits on one page, with the title, the note and both sections`() {
        val pages = RegisterPagination.pages("Register 2026", "Own record", listOf(section("T", 2), section("P", 1)), linesPerPage = 30)

        assertEquals(1, pages.size)
        assertEquals(
            listOf("Title", "Note", "Gap", "SectionTitle", "ColumnHeader", "Row", "Row", "Gap", "SectionTitle", "ColumnHeader", "Row"),
            kinds(pages.single()),
        )
    }

    @Test
    fun `TR-05 a long section continues on the next page with its column header repeated`() {
        val pages = RegisterPagination.pages("R", "N", listOf(section("T", 40)), linesPerPage = 20)

        assertTrue(pages.size >= 3)
        pages.drop(1).forEach { page -> assertEquals("ColumnHeader", kinds(page).first()) }
        assertEquals(40, pages.flatten().count { it is PdfLine.Row })
        pages.forEach { assertTrue(it.size <= 20) }
    }

    @Test
    fun `TR-05 a section title is never left alone at the bottom of a page`() {
        val pages = RegisterPagination.pages("R", "N", listOf(section("T", 14), section("P", 3)), linesPerPage = 20)

        pages.forEach { page ->
            val last = page.lastOrNull()
            assertTrue(last !is PdfLine.SectionTitle && last !is PdfLine.ColumnHeader, "page ends with ${last?.let { it::class.simpleName }}")
        }
        assertEquals(17, pages.flatten().count { it is PdfLine.Row })
    }

    @Test
    fun `TR-05 an empty section is left out, and an empty register still has a page with the title`() {
        val pages = RegisterPagination.pages("R", "N", listOf(section("T", 0), section("P", 0)), linesPerPage = 20)

        assertEquals(1, pages.size)
        assertEquals(listOf("Title", "Note"), kinds(pages.single()))
    }

    @Test
    fun `no row is lost at any page height`() {
        for (height in 6..25) {
            val pages = RegisterPagination.pages("R", "N", listOf(section("T", 23), section("P", 9)), linesPerPage = height)

            assertEquals(32, pages.flatten().count { it is PdfLine.Row }, "height $height")
            pages.forEach { assertTrue(it.size <= height, "height $height") }
        }
    }
}
