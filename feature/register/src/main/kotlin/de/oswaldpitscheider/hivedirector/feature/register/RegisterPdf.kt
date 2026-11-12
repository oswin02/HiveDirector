package de.oswaldpitscheider.hivedirector.feature.register

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * TR-05: writes the register as a PDF. The pages of text are A4 landscape, so the tables have room; every receipt that
 * is an image follows on a page of its own, upright or lying as the picture is.
 */
internal object RegisterPdf {
    const val PAGE_WIDTH_PT = 842
    const val PAGE_HEIGHT_PT = 595
    const val MARGIN_PT = 36
    const val LINE_HEIGHT_PT = 16

    /** How many lines fit on a page of text. */
    val LINES_PER_PAGE: Int = (PAGE_HEIGHT_PT - 2 * MARGIN_PT) / LINE_HEIGHT_PT

    /** Writes [pages] and then one page per picture of [images]; a picture that cannot be decoded is left out. */
    fun write(file: File, pages: List<List<PdfLine>>, images: List<ByteArray>) {
        val document = PdfDocument()
        try {
            var number = 0
            pages.forEach { lines ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, ++number).create())
                drawText(page.canvas, lines)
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
        if (imageWidth > imageHeight) PAGE_WIDTH_PT to PAGE_HEIGHT_PT else PAGE_HEIGHT_PT to PAGE_WIDTH_PT

    /** Where a picture goes on its page: as large as the margins allow, in proportion and centred. */
    fun imageRect(imageWidth: Int, imageHeight: Int, pageWidth: Int, pageHeight: Int): RectF {
        val scale = min((pageWidth - 2 * MARGIN_PT).toFloat() / imageWidth, (pageHeight - 2 * MARGIN_PT).toFloat() / imageHeight)
        val w = imageWidth * scale
        val h = imageHeight * scale
        val left = (pageWidth - w) / 2
        val top = (pageHeight - h) / 2
        return RectF(left, top, left + w, top + h)
    }

    /** Draws the lines of one page of text. */
    fun drawText(canvas: android.graphics.Canvas, lines: List<PdfLine>) {
        val normal = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; typeface = Typeface.DEFAULT_BOLD }
        val width = (PAGE_WIDTH_PT - 2 * MARGIN_PT).toFloat()
        var y = MARGIN_PT.toFloat()
        lines.forEach { line ->
            y += LINE_HEIGHT_PT
            when (line) {
                is PdfLine.Title -> canvas.drawText(line.text, MARGIN_PT.toFloat(), y, Paint(bold).apply { textSize = 16f })
                is PdfLine.Note -> canvas.drawText(fit(line.text, normal, width), MARGIN_PT.toFloat(), y, normal)
                PdfLine.Gap -> Unit
                is PdfLine.SectionTitle -> canvas.drawText(line.text, MARGIN_PT.toFloat(), y, Paint(bold).apply { textSize = 12f })
                is PdfLine.ColumnHeader -> {
                    cells(canvas, line.cells, y, bold, width)
                    canvas.drawLine(MARGIN_PT.toFloat(), y + 3, MARGIN_PT + width, y + 3, normal)
                }
                is PdfLine.Row -> cells(canvas, line.cells, y, normal, width)
            }
        }
    }

    /** The cells side by side, each in an equal share of the width and cut with an ellipsis when too long. */
    private fun cells(canvas: android.graphics.Canvas, cells: List<String>, y: Float, paint: Paint, width: Float) {
        if (cells.isEmpty()) return
        val column = width / cells.size
        cells.forEachIndexed { index, text -> canvas.drawText(fit(text, paint, column - 6), MARGIN_PT + index * column, y, paint) }
    }

    private fun fit(text: String, paint: Paint, width: Float): String {
        if (paint.measureText(text) <= width) return text
        val count = paint.breakText(text, true, width - paint.measureText("…"), null)
        return text.take(max(count, 0)) + "…"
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
