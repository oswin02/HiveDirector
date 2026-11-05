package de.oswaldpitscheider.hivedirector.feature.labels

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLines
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LabelPdfTest {

    private fun labels(count: Int) = (1..count).map { LabelContent("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-00$it", "V-00$it") }

    @Test
    fun `QR-15 more labels than fit on a page continue on further pages`() {
        val pages = PlacedLabel.pages(LabelPage.DEFAULT, labels(13))

        assertEquals(listOf(12, 1), pages.map { it.size })
        assertEquals("V-0013", pages[1].single().content.title)
    }

    @Test
    fun `QR-14 an A4 page measures 595 x 842 points and mm are converted to points`() {
        assertEquals(595, LabelPdf.PAGE_WIDTH_PT)
        assertEquals(842, LabelPdf.PAGE_HEIGHT_PT)
        assertEquals(170.08f, LabelPdf.points(60), 0.01f)
    }

    @Test
    fun `QR-13 the printed QR code of a label reads back as its content`() {
        val page = PlacedLabel.pages(LabelPage.DEFAULT, labels(1)).single()
        // Three times the PDF resolution, like a printout.
        val scale = 3
        val bitmap = Bitmap.createBitmap(LabelPdf.PAGE_WIDTH_PT * scale, LabelPdf.PAGE_HEIGHT_PT * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply {
            drawColor(Color.WHITE)
            scale(scale.toFloat(), scale.toFloat())
        }

        LabelPdf.drawPage(canvas, page)

        assertEquals("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-001", decode(bitmap))
    }

    private val texts = LabelTexts(appName = "Managed with HiveDirector", appSite = "hivedirector.app", typeName = { "Zander" }, icon = null)

    private fun render(label: LabelContent): Pair<Bitmap, PlacedLabel> {
        val placed = PlacedLabel.pages(LabelPage.DEFAULT, listOf(label)).single().single()
        val scale = 3
        val bitmap = Bitmap.createBitmap(LabelPdf.PAGE_WIDTH_PT * scale, LabelPdf.PAGE_HEIGHT_PT * scale, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply {
            drawColor(Color.WHITE)
            scale(scale.toFloat(), scale.toFloat())
        }
        LabelPdf.drawPage(canvas, listOf(placed), texts)
        return bitmap to placed
    }

    @Test
    fun `QR-28 QR-31 QR-37 QR-38 the label is filled with the type colour, white in the notches, and the QR code reads back`() {
        val code = "https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-001&t=ZANDER"
        val green = 0x2E9B4F
        val label = LabelContent(code, "Große Blaue", number = "V-001", type = HiveTypeLabel.Predefined(HiveType.ZANDER), colour = green, appLine = true)

        val (bitmap, placed) = render(label)

        assertEquals(code, decode(bitmap))
        val rect = placed.rect
        fun pixel(xMm: Float, yMm: Float) =
            bitmap.getPixel((LabelPdf.points(rect.xMm) * 3 + xMm * 72f / 25.4f * 3).toInt(), (LabelPdf.points(rect.yMm) * 3 + yMm * 72f / 25.4f * 3).toInt()) and 0xFFFFFF
        // Three times the PDF resolution: the fill next to the QR code, the middle of a notch, and the white field.
        assertEquals(green, pixel(4f, 32f))
        assertEquals(0xFFFFFF, pixel(5f, 5f))
        val lines = LabelLines.place(rect.widthMm, rect.heightMm, details = true, appLine = true)
        assertEquals(0xFFFFFF, pixel(lines.qrLeftMm - 0.7f, lines.qrTopMm + lines.qrSideMm / 2))
    }

    @Test
    fun `QR-32 QR-41 a name and the number with the type of 20 characters each fit the default label at their minimum size`() {
        val lines = LabelLines.place(60, 65, details = true, appLine = true)
        val name = LabelPdf.fit("Wildblumenwiese Nord", LabelPdf.mmToPoints(lines.name.widthMm), LabelPdf.mmToPoints(lines.name.heightMm), LabelPdf.NAME_MIN_PT, bold = true)
        val details = LabelPdf.fit("V-2026-Obstwiese-014 · Deutsch Normalmaß", LabelPdf.mmToPoints(lines.details!!.widthMm), LabelPdf.mmToPoints(lines.details!!.heightMm), LabelPdf.DETAILS_MIN_PT, bold = true)

        assertTrue(name.size >= LabelPdf.NAME_MIN_PT && !name.shortened)
        assertTrue(details.size >= LabelPdf.DETAILS_MIN_PT && !details.shortened)
    }

    @Test
    fun `QR-32 a name too long even at its minimum size is shortened with an ellipsis`() {
        val fitted = LabelPdf.fit("Große Blaue Beute am Waldrand hinter dem Bach", 100f, 30f, LabelPdf.NAME_MIN_PT, bold = true)

        assertEquals(LabelPdf.NAME_MIN_PT, fitted.size, 0.01f)
        assertTrue(fitted.shortened && fitted.text.endsWith("…"))
    }

    private fun decode(bitmap: Bitmap): String {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    }
}
