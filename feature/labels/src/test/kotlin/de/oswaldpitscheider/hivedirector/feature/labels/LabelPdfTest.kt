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
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneycombPattern
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLines
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.TextBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
        val lines = LabelLines.place(rect.widthMm, rect.heightMm, name = true, type = true, appLine = true)
        assertEquals(0xFFFFFF, pixel(lines.qrLeftMm - 0.7f, lines.qrTopMm + lines.qrSideMm / 2))
    }

    @Test
    fun `QR-48 the coloured area shows a honeycomb in the colour of the band`() {
        val green = 0x2E9B4F
        val (bitmap, placed) = render(LabelContent("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-001", "V-001", colour = green))
        val rect = placed.rect
        val lines = LabelLines.place(rect.widthMm, rect.heightMm, name = false, type = false, appLine = false)
        // An upright edge left of the QR field, at its height, away from the notches.
        val (top, bottom) = HoneycombPattern.lines(rect.widthMm.toFloat(), rect.heightMm.toFloat())
            .filter { it.size == 2 }
            .map { it[0] to it[1] }
            .first { (a, b) -> a.first in 1f..(lines.qrLeftMm - lines.fieldMm - 1f) && a.second > lines.qrTopMm && b.second < lines.qrTopMm + lines.qrSideMm }

        assertEquals(LabelColours.band(green), pixelAt(bitmap, placed, top.first, (top.second + bottom.second) / 2))
    }

    @Test
    fun `QR-48 QR-31 no line of the honeycomb touches the letters, which keep the plain colour around them`() {
        // White letters on blue: their soft edges blend towards white, never into the darker band colour.
        val blue = 0x2F6FDE
        val (bitmap, placed) = render(LabelContent("https://hivedirector.app/h/3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f?n=V-001", "WWWWWWWW", colour = blue))
        val rect = placed.rect
        val name = LabelLines.place(rect.widthMm, rect.heightMm, name = false, type = false, appLine = false).number
        val band = LabelColours.band(blue)
        fun px(mm: Float, origin: Int) = (LabelPdf.points(origin) * 3 + mm * 72f / 25.4f * 3).toInt()
        val xs = px(name.xMm, rect.xMm)..px(name.xMm + name.widthMm, rect.xMm)
        val ys = px(name.topMm, rect.yMm)..px(name.topMm + name.heightMm, rect.yMm)
        var letters = 0

        for (x in xs) for (y in ys) {
            if (bitmap.getPixel(x, y) and 0xFFFFFF != 0xFFFFFF) continue
            letters++
            for (dx in -2..2) for (dy in -2..2) assertNotEquals("band colour next to a letter at $x, $y", band, bitmap.getPixel(x + dx, y + dy) and 0xFFFFFF)
        }
        assertTrue(letters > 100)
    }

    private fun pixelAt(bitmap: Bitmap, placed: PlacedLabel, xMm: Float, yMm: Float) =
        bitmap.getPixel((LabelPdf.points(placed.rect.xMm) * 3 + xMm * 72f / 25.4f * 3).toInt(), (LabelPdf.points(placed.rect.yMm) * 3 + yMm * 72f / 25.4f * 3).toInt()) and 0xFFFFFF

    @Test
    fun `QR-32 QR-41 a number, a name and a type of 20 characters each fit the default label at their minimum size`() {
        val lines = LabelLines.place(60, 65, name = true, type = true, appLine = true)
        fun fits(text: String, box: TextBox, min: Float) =
            LabelPdf.fit(text, LabelPdf.mmToPoints(box.widthMm), LabelPdf.mmToPoints(box.heightMm), min, bold = true).let { it.size >= min && !it.shortened }

        assertTrue(fits("V-2026-Obstwiese-014", lines.number, LabelPdf.NUMBER_MIN_PT))
        assertTrue(fits("Wildblumenwiese Nord", lines.name!!, LabelPdf.NAME_MIN_PT))
        val strip = lines.type!!
        assertTrue(LabelPdf.fit("Deutsch Normalmaß 20", LabelPdf.mmToPoints(strip.heightMm), LabelPdf.mmToPoints(strip.widthMm), LabelPdf.TYPE_MIN_PT, bold = false).let { it.size >= LabelPdf.TYPE_MIN_PT && !it.shortened })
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
