package de.oswaldpitscheider.hivedirector.feature.labels

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLayout
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelRect
import de.oswaldpitscheider.hivedirector.core.ui.qr.QrMatrix
import java.io.OutputStream

/**
 * Writes the labels as a PDF of A4 pages (QR-10, QR-15): each label with a thin cutting frame (QR-17), the QR
 * code and the hive's name below it (QR-13). Positions come from [LabelLayout] (QR-14).
 */
object LabelPdf {
    /** A4 in PDF points (1/72 inch). */
    const val PAGE_WIDTH_PT = 595
    const val PAGE_HEIGHT_PT = 842

    private const val MM_PER_INCH = 25.4f
    private const val POINTS_PER_INCH = 72f

    fun points(mm: Int): Float = mm.toFloat() * POINTS_PER_INCH / MM_PER_INCH

    /** The labels with their places, one list per page (QR-14, QR-15). */
    fun pages(page: LabelPage, labels: List<LabelContent>): List<List<Pair<LabelRect, LabelContent>>> {
        var index = 0
        return LabelLayout.place(page, labels.size).map { rects -> rects.map { it to labels[index++] } }
    }

    /** Draws one page in PDF points; the PDF and the tests use the same drawing. */
    fun drawPage(canvas: Canvas, labels: List<Pair<LabelRect, LabelContent>>) {
        labels.forEach { (rect, label) -> drawLabel(canvas, rect, label) }
    }

    /** Returns the number of pages written. */
    fun write(page: LabelPage, labels: List<LabelContent>, out: OutputStream): Int {
        val pages = pages(page, labels)
        val document = PdfDocument()
        try {
            pages.forEachIndexed { number, content ->
                val pdfPage = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, number + 1).create())
                drawPage(pdfPage.canvas, content)
                document.finishPage(pdfPage)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
        return pages.size
    }

    private val frame = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        color = Color.GRAY
    }
    private val dark = Paint().apply {
        style = Paint.Style.FILL
        color = Color.BLACK
        isAntiAlias = false
    }
    private val text = TextPaint().apply {
        color = Color.BLACK
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
    }

    private fun drawLabel(canvas: Canvas, rect: LabelRect, label: LabelContent) {
        val box = RectF(points(rect.xMm), points(rect.yMm), points(rect.xMm + rect.widthMm), points(rect.yMm + rect.heightMm))
        canvas.drawRect(box, frame)

        // The name takes about a sixth of the label, the QR code fills the rest as a square.
        val padding = points(2)
        text.textSize = (box.height() / 9f).coerceIn(8f, 18f)
        val textHeight = text.textSize * 1.4f
        val side = minOf(box.width() - 2 * padding, box.height() - 2 * padding - textHeight)
        val left = box.centerX() - side / 2
        val top = box.top + padding
        val matrix = QrMatrix.encode(label.code)
        val module = side / matrix.size
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix[x, y]) canvas.drawRect(left + x * module, top + y * module, left + (x + 1) * module, top + (y + 1) * module, dark)
            }
        }
        val title = TextUtils.ellipsize(label.title, text, box.width() - 2 * padding, TextUtils.TruncateAt.END).toString()
        canvas.drawText(title, box.centerX(), top + side + text.textSize, text)
    }
}
