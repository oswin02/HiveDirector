package de.oswaldpitscheider.hivedirector.feature.labels

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import org.junit.Assert.assertEquals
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

    private fun decode(bitmap: Bitmap): String {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    }
}
