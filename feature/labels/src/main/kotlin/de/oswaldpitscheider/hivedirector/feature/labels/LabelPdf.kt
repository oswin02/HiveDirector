package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.nameRes
import androidx.core.content.ContextCompat
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLines
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.TextLine
import java.io.OutputStream

/**
 * Writes the labels as a PDF of A4 pages (QR-10, QR-15): each label with a thin cutting frame (QR-17) and a frame
 * in its type colour (QR-37), the QR code, the hive's name, number and type and the line with the app icon (QR-28),
 * placed by [LabelLines] (QR-32). Positions on the page come from [PlacedLabel.pages] (QR-14).
 */
object LabelPdf {
    /** A4 in PDF points (1/72 inch). */
    const val PAGE_WIDTH_PT = 595
    const val PAGE_HEIGHT_PT = 842

    private const val MM_PER_INCH = 25.4f
    private const val POINTS_PER_INCH = 72f

    fun points(mm: Int): Float = mm.toFloat() * POINTS_PER_INCH / MM_PER_INCH

    /** Draws one page in PDF points; the PDF and the tests use the same drawing. */
    fun drawPage(canvas: Canvas, labels: List<PlacedLabel>, texts: LabelTexts = LabelTexts.NONE) {
        labels.forEach { drawLabel(canvas, it, texts) }
    }

    /** Returns the number of pages written. */
    fun write(page: LabelPage, labels: List<LabelContent>, out: OutputStream, texts: LabelTexts = LabelTexts.NONE): Int {
        val pages = PlacedLabel.pages(page, labels)
        val document = PdfDocument()
        try {
            pages.forEachIndexed { number, content ->
                val pdfPage = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, number + 1).create())
                drawPage(pdfPage.canvas, content, texts)
                document.finishPage(pdfPage)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
        return pages.size
    }

    /** QR-37: the coloured frame lies inside the thin cutting frame, 1.5 mm wide. */
    private const val FRAME_MM = 1.5f

    private val cut = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        color = Color.GRAY
    }
    private val frame = Paint().apply {
        style = Paint.Style.STROKE
        isAntiAlias = false
    }
    private val white = Paint().apply {
        style = Paint.Style.FILL
        color = Color.WHITE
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

    private fun pointsOf(mm: Float): Float = mm * POINTS_PER_INCH / MM_PER_INCH

    private fun drawLabel(canvas: Canvas, placed: PlacedLabel, texts: LabelTexts) {
        val (rect, label, matrix) = placed
        val box = RectF(points(rect.xMm), points(rect.yMm), points(rect.xMm + rect.widthMm), points(rect.yMm + rect.heightMm))
        // QR-31: white inside, the frame in the type colour (QR-37), the thin cutting frame around it (QR-17).
        canvas.drawRect(box, white)
        val frameWidth = pointsOf(FRAME_MM)
        frame.strokeWidth = frameWidth
        frame.color = Color.rgb(label.colour shr 16 and 0xFF, label.colour shr 8 and 0xFF, label.colour and 0xFF)
        canvas.drawRect(box.left + frameWidth / 2, box.top + frameWidth / 2, box.right - frameWidth / 2, box.bottom - frameWidth / 2, frame)
        canvas.drawRect(box, cut)

        val lines = LabelLines.place(rect.widthMm, rect.heightMm, label.number != null, label.type != null, label.appLine && texts.appLine.isNotEmpty())
        // QR-31: the matrix includes its white quiet zone of four modules.
        val side = pointsOf(lines.qrSideMm)
        val left = box.centerX() - side / 2
        val top = box.top + pointsOf(lines.qrTopMm)
        val module = side / matrix.size
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix[x, y]) canvas.drawRect(left + x * module, top + y * module, left + (x + 1) * module, top + (y + 1) * module, dark)
            }
        }
        val width = box.width() - 2 * pointsOf(LabelLines.PADDING_MM)
        drawLine(canvas, label.title, box, lines.name, width, bold = true)
        lines.number?.let { drawLine(canvas, label.number.orEmpty(), box, it, width, bold = false) }
        lines.type?.let { line -> label.type?.let { drawLine(canvas, texts.typeName(it), box, line, width, bold = false) } }
        lines.appLine?.let { drawAppLine(canvas, texts, box, it, width) }
    }

    /** QR-32: a text too long for its line is shortened with "…". */
    private fun drawLine(canvas: Canvas, value: String, box: RectF, line: TextLine, width: Float, bold: Boolean) {
        text.textSize = pointsOf(line.heightMm) / 1.25f
        text.isFakeBoldText = bold
        val shown = TextUtils.ellipsize(value, text, width, TextUtils.TruncateAt.END).toString()
        canvas.drawText(shown, box.centerX(), box.top + pointsOf(line.topMm + line.heightMm) - text.descent(), text)
        text.isFakeBoldText = false
    }

    /** QR-28: the app icon in colour (QR-31) and the line "Managed with HiveDirector · hivedirector.app", centred. */
    private fun drawAppLine(canvas: Canvas, texts: LabelTexts, box: RectF, line: TextLine, width: Float) {
        val height = pointsOf(line.heightMm)
        text.textSize = height / 1.6f
        val iconSide = if (texts.icon != null) height else 0f
        val gap = if (texts.icon != null) height / 4 else 0f
        val shown = TextUtils.ellipsize(texts.appLine, text, width - iconSide - gap, TextUtils.TruncateAt.END).toString()
        val total = iconSide + gap + text.measureText(shown)
        val start = box.centerX() - total / 2
        val top = box.top + pointsOf(line.topMm)
        texts.icon?.let { icon ->
            icon.setBounds(start.toInt(), top.toInt(), (start + iconSide).toInt(), (top + iconSide).toInt())
            icon.draw(canvas)
        }
        text.textAlign = Paint.Align.LEFT
        canvas.drawText(shown, start + iconSide + gap, top + height / 2 - (text.ascent() + text.descent()) / 2, text)
        text.textAlign = Paint.Align.CENTER
    }
}

/** The texts and the icon of the labels in the app's language (QR-28, QR-30); [icon] is the app icon in colour. */
class LabelTexts(val appLine: String, val typeName: (HiveTypeLabel) -> String, val icon: Drawable?) {
    companion object {
        val NONE = LabelTexts("", { "" }, null)

        fun of(context: Context): LabelTexts = LabelTexts(
            appLine = context.getString(R.string.labels_app_line),
            typeName = { label ->
                when (label) {
                    is HiveTypeLabel.Predefined -> context.getString(label.type.nameRes())
                    is HiveTypeLabel.Own -> label.name
                    HiveTypeLabel.DeletedOwn -> context.getString(UiR.string.core_ui_hive_type_deleted)
                }
            },
            icon = ContextCompat.getDrawable(context, R.drawable.labels_app_icon),
        )
    }
}
