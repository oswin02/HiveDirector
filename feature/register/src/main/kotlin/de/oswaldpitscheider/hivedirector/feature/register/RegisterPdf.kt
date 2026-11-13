package de.oswaldpitscheider.hivedirector.feature.register

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * TR-05: writes the register as a PDF. The pages of text are A4 landscape, so the tables have room; every receipt that
 * is an image follows on a page of its own, upright or lying as the picture is.
 */
internal object RegisterPdf {
    /** Writes [pages] and then one page per picture of [images]; a picture that cannot be decoded is left out. */
    fun write(file: File, pages: List<List<PdfLine>>, images: List<ByteArray>) {
        val document = PdfDocument()
        try {
            var number = 0
            pages.forEach { lines ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(TextPagePdf.PAGE_WIDTH_PT, TextPagePdf.PAGE_HEIGHT_PT, ++number).create())
                TextPagePdf.drawText(page.canvas, lines)
                document.finishPage(page)
            }
            images.forEach { bytes ->
                val bitmap = decode(bytes) ?: return@forEach
                val (width, height) = imagePageSize(bitmap.width, bitmap.height)
                val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, ++number).create())
                page.canvas.drawBitmap(bitmap, null, imageRect(bitmap.width, bitmap.height, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
                document.finishPage(page)
                bitmap.recycle()
            }
            file.parentFile?.mkdirs()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }

    /** A receipt page lies when its picture does, and stands otherwise: width and height in points. */
    fun imagePageSize(imageWidth: Int, imageHeight: Int): Pair<Int, Int> =
        if (imageWidth > imageHeight) TextPagePdf.PAGE_WIDTH_PT to TextPagePdf.PAGE_HEIGHT_PT else TextPagePdf.PAGE_HEIGHT_PT to TextPagePdf.PAGE_WIDTH_PT

    /** Where a picture goes on its page: as large as the margins allow, in proportion and centred. */
    fun imageRect(imageWidth: Int, imageHeight: Int, pageWidth: Int, pageHeight: Int): RectF {
        val scale = min((pageWidth - 2 * TextPagePdf.MARGIN_PT).toFloat() / imageWidth, (pageHeight - 2 * TextPagePdf.MARGIN_PT).toFloat() / imageHeight)
        val w = imageWidth * scale
        val h = imageHeight * scale
        val left = (pageWidth - w) / 2
        val top = (pageHeight - h) / 2
        return RectF(left, top, left + w, top + h)
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_IMAGE_SIDE_PX) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private const val MAX_IMAGE_SIDE_PX = 2000
}
