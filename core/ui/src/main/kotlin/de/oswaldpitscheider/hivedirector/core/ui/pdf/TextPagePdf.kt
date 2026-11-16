package de.oswaldpitscheider.hivedirector.core.ui.pdf

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import kotlin.math.max

/** Pages of text lines and tables on A4 landscape sheets, shared by the reports that are written as PDF (TR-05, VL-08). */
object TextPagePdf {
    const val PAGE_WIDTH_PT = 842
    const val PAGE_HEIGHT_PT = 595
    const val MARGIN_PT = 36
    const val LINE_HEIGHT_PT = 16

    /** How many lines fit on a page of text. */
    const val LINES_PER_PAGE: Int = (PAGE_HEIGHT_PT - 2 * MARGIN_PT) / LINE_HEIGHT_PT

    /** Writes the [pages] of text lines as a PDF to [file] (TR-05, VL-08, HQ-11). */
    fun write(file: File, pages: List<List<PdfLine>>) {
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, lines ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, index + 1).create())
                drawText(page.canvas, lines)
                document.finishPage(page)
            }
            file.parentFile?.mkdirs()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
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
}
