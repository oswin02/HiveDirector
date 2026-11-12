package de.oswaldpitscheider.hivedirector.feature.register

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

// TR-05: the PDF file of the register.
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RegisterPdfTest {

    private val lines = listOf(
        PdfLine.Title("Treatment register 2026"), PdfLine.Note("Own record"), PdfLine.Gap, PdfLine.SectionTitle("Treatments"),
        PdfLine.ColumnHeader(listOf("Date", "Colony", "Product")), PdfLine.Row(listOf("20 Jul 2026", "Linde", "Oxalsäure")),
    )

    private fun bitmapOfPage(drawn: List<PdfLine>): Bitmap {
        val bitmap = Bitmap.createBitmap(RegisterPdf.PAGE_WIDTH_PT, RegisterPdf.PAGE_HEIGHT_PT, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        RegisterPdf.drawText(Canvas(bitmap), drawn)
        return bitmap
    }

    private fun dark(bitmap: Bitmap, top: Int, bottom: Int): Boolean =
        (top until bottom).any { y -> (0 until bitmap.width).any { x -> bitmap.getPixel(x, y) != Color.WHITE } }

    @Test
    fun `TR-05 every line is drawn on its own row of the page, a gap stays empty`() {
        val page = bitmapOfPage(lines)

        val rowHeight = RegisterPdf.LINE_HEIGHT_PT
        val first = RegisterPdf.MARGIN_PT
        // The title, the note, the section title, the column headings and the row have ink; the gap row (third) has none.
        assertTrue(dark(page, first, first + rowHeight))
        assertTrue(dark(page, first + rowHeight, first + 2 * rowHeight))
        assertFalse(dark(page, first + 2 * rowHeight + 2, first + 3 * rowHeight - 2))
        assertTrue(dark(page, first + 3 * rowHeight, first + 4 * rowHeight))
        assertTrue(dark(page, first + 5 * rowHeight, first + 6 * rowHeight))
    }

    @Test
    fun `TR-05 nothing is drawn below the lines of a page, and the margins stay white`() {
        val page = bitmapOfPage(lines)

        assertFalse(dark(page, 0, RegisterPdf.MARGIN_PT))
        assertFalse(dark(page, RegisterPdf.MARGIN_PT + 6 * RegisterPdf.LINE_HEIGHT_PT + 4, RegisterPdf.PAGE_HEIGHT_PT))
    }

    @Test
    fun `TR-05 a receipt picture lies on a landscape page and a tall one stands on a portrait page`() {
        assertEquals(RegisterPdf.PAGE_WIDTH_PT to RegisterPdf.PAGE_HEIGHT_PT, RegisterPdf.imagePageSize(4000, 3000))
        assertEquals(RegisterPdf.PAGE_HEIGHT_PT to RegisterPdf.PAGE_WIDTH_PT, RegisterPdf.imagePageSize(300, 600))
    }

    @Test
    fun `TR-05 a receipt picture is as large as the margins allow, in proportion and centred`() {
        val rect = RegisterPdf.imageRect(2000, 1000, RegisterPdf.PAGE_WIDTH_PT, RegisterPdf.PAGE_HEIGHT_PT)

        assertEquals(2f, rect.width() / rect.height(), 0.001f)
        assertEquals(RegisterPdf.PAGE_WIDTH_PT - 2f * RegisterPdf.MARGIN_PT, rect.width(), 0.5f)
        assertEquals((RegisterPdf.PAGE_WIDTH_PT - rect.width()) / 2, rect.left, 0.5f)
        assertEquals((RegisterPdf.PAGE_HEIGHT_PT - rect.height()) / 2, rect.top, 0.5f)
    }

    @Test
    fun `TR-05 a tall picture is limited by the height of its page`() {
        val rect = RegisterPdf.imageRect(300, 600, RegisterPdf.PAGE_HEIGHT_PT, RegisterPdf.PAGE_WIDTH_PT)

        assertEquals(RegisterPdf.PAGE_WIDTH_PT - 2f * RegisterPdf.MARGIN_PT, rect.height(), 0.5f)
        assertTrue(rect.width() < RegisterPdf.PAGE_HEIGHT_PT - 2f * RegisterPdf.MARGIN_PT)
    }
}
