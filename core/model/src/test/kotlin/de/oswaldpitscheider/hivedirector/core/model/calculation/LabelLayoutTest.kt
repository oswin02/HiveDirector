package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class LabelLayoutTest {

    private val default = LabelPage.DEFAULT

    @Test
    fun `QR-11 the default labels are 60 x 65 mm with 10 mm margin and no gap, 3 x 4 per page`() {
        assertEquals(LabelPage(labelWidthMm = 60, labelHeightMm = 65, marginMm = 10, gapMm = 0), default)
        assertEquals(3, default.columns)
        assertEquals(4, default.rows)
        assertEquals(12, default.labelsPerPage)
    }

    @ParameterizedTest
    @CsvSource(
        "50, 50, 10, 0, 3, 5",
        "40, 40, 10, 0, 4, 6",
        "95, 138, 10, 0, 2, 2",
        "60, 65, 10, 6, 2, 3",
        "190, 277, 10, 0, 1, 1",
        "20, 20, 0, 0, 10, 14",
    )
    fun `QR-11 as many labels as fit on A4 for the chosen size`(width: Int, height: Int, margin: Int, gap: Int, columns: Int, rows: Int) {
        val page = LabelPage(width, height, margin, gap)

        assertEquals(columns, page.columns)
        assertEquals(rows, page.rows)
    }

    @Test
    fun `QR-14 positions of the default page, row by row from the top left, in mm`() {
        val labels = LabelLayout.place(default, count = 12).single()

        assertEquals(LabelRect(xMm = 10, yMm = 10, widthMm = 60, heightMm = 65), labels[0])
        assertEquals(LabelRect(xMm = 70, yMm = 10, widthMm = 60, heightMm = 65), labels[1])
        assertEquals(LabelRect(xMm = 130, yMm = 10, widthMm = 60, heightMm = 65), labels[2])
        assertEquals(LabelRect(xMm = 10, yMm = 75, widthMm = 60, heightMm = 65), labels[3])
        assertEquals(LabelRect(xMm = 130, yMm = 205, widthMm = 60, heightMm = 65), labels[11])
    }

    @Test
    fun `QR-17 by default the labels lie edge to edge, so one cut separates neighbours`() {
        val (first, second) = LabelLayout.place(default, count = 2).single()

        assertEquals(first.xMm + first.widthMm, second.xMm)
    }

    @Test
    fun `QR-14 with a gap the labels move apart`() {
        val labels = LabelLayout.place(default.copy(gapMm = 4), count = 4).single()

        assertEquals(LabelRect(xMm = 74, yMm = 10, widthMm = 60, heightMm = 65), labels[1])
        assertEquals(LabelRect(xMm = 10, yMm = 79, widthMm = 60, heightMm = 65), labels[3])
    }

    @Test
    fun `QR-15 more labels than fit on a page continue on further pages`() {
        val pages = LabelLayout.place(default, count = 26)

        assertEquals(listOf(12, 12, 2), pages.map { it.size })
        assertEquals(pages[0][0], pages[2][0])
    }

    @Test
    fun `QR-14 no labels give no pages`() {
        assertTrue(LabelLayout.place(default, count = 0).isEmpty())
    }

    @Test
    fun `QR-14 settings fit only when at least one label fits on A4`() {
        assertTrue(LabelLayout.fits(LabelPage(190, 277, 10, 0)))
        assertFalse(LabelLayout.fits(LabelPage(191, 277, 10, 0)))
        assertFalse(LabelLayout.fits(LabelPage(190, 278, 10, 0)))
        assertFalse(LabelLayout.fits(LabelPage(60, 65, 0, 0).copy(marginMm = 120)))
    }
}
