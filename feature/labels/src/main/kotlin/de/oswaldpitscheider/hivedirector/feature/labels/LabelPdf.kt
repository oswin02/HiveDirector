package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.model.calculation.TextBox
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelShape
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import android.graphics.Typeface
import android.graphics.Path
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
import java.io.OutputStream

/**
 * Writes the labels as a PDF of A4 pages (QR-10, QR-15): each label filled with its type colour (QR-37) with notches
 * for thumbtacks and a thin cutting frame (QR-17, QR-28), the name, the QR code on a white field, number and type and
 * the band with the app icon, placed by [LabelLines] (QR-32) in readable sizes and colours (QR-31). Positions on the
 * page come from [PlacedLabel.pages] (QR-14).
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

    const val NAME_MIN_PT = 8f
    const val DETAILS_MIN_PT = 6.5f
    const val APP_MIN_PT = 5.5f

    private const val FIELD_RADIUS_MM = 2f

    private val cut = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        color = Color.GRAY
    }
    private val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val white = Paint().apply {
        style = Paint.Style.FILL
        color = Color.WHITE
        isAntiAlias = true
    }
    private val dark = Paint().apply {
        style = Paint.Style.FILL
        color = Color.BLACK
        isAntiAlias = false
    }
    // Linear text keeps even letter spacing when the screen preview scales the page down.
    private val text = TextPaint().apply {
        isAntiAlias = true
        isLinearText = true
        isSubpixelText = true
        textAlign = Paint.Align.CENTER
    }

    fun mmToPoints(mm: Float): Float = mm * POINTS_PER_INCH / MM_PER_INCH

    private fun pointsOf(mm: Float): Float = mmToPoints(mm)

    private fun color(rgb: Int): Int = Color.rgb(rgb shr 16 and 0xFF, rgb shr 8 and 0xFF, rgb and 0xFF)

    /** A text with the size it is drawn at; [shortened] when it did not fit even at its minimum. */
    data class Fitted(val text: String, val size: Float, val shortened: Boolean)

    /**
     * QR-32: the largest font size up to what the line's height allows that fits [widthPt], but not below [minPt];
     * text that does not fit at [minPt] is shortened with "…".
     */
    fun fit(value: String, widthPt: Float, heightPt: Float, minPt: Float, bold: Boolean): Fitted {
        text.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        var size = maxOf(heightPt / 1.2f, minPt)
        while (size > minPt) {
            text.textSize = size
            if (text.measureText(value) <= widthPt) return Fitted(value, size, shortened = false)
            size = maxOf(size - 0.25f, minPt)
        }
        text.textSize = minPt
        if (text.measureText(value) <= widthPt) return Fitted(value, minPt, shortened = false)
        return Fitted(TextUtils.ellipsize(value, text, widthPt, TextUtils.TruncateAt.END).toString(), minPt, shortened = true)
    }

    private fun drawLabel(canvas: Canvas, placed: PlacedLabel, texts: LabelTexts) {
        val (rect, label, matrix) = placed
        val left = points(rect.xMm)
        val top = points(rect.yMm)
        fun x(mm: Float) = left + pointsOf(mm)
        fun y(mm: Float) = top + pointsOf(mm)
        val lines = LabelLines.place(rect.widthMm, rect.heightMm, label.number != null || label.type != null, label.appLine && texts.appName.isNotEmpty())

        // QR-28, QR-37: the type colour with a notch for a thumbtack at each corner; white behind it.
        val shape = Path()
        LabelShape.outline(rect.widthMm.toFloat(), rect.heightMm.toFloat()).forEachIndexed { i, (px, py) ->
            if (i == 0) shape.moveTo(x(px), y(py)) else shape.lineTo(x(px), y(py))
        }
        shape.close()
        canvas.save()
        canvas.clipPath(shape)
        fill.color = color(label.colour)
        canvas.drawRect(left, top, left + points(rect.widthMm), top + points(rect.heightMm), fill)
        lines.appBand?.let { band ->
            fill.color = color(LabelColours.band(label.colour))
            canvas.drawRect(left, y(band.topMm), left + points(rect.widthMm), top + points(rect.heightMm), fill)
        }
        canvas.restore()
        canvas.drawRect(left, top, left + points(rect.widthMm), top + points(rect.heightMm), cut)

        // QR-31: the QR code black on a white field; the matrix includes its quiet zone of four modules.
        val field = pointsOf(lines.fieldMm)
        val qrLeft = x(lines.qrLeftMm)
        val qrTop = y(lines.qrTopMm)
        val side = pointsOf(lines.qrSideMm)
        val radius = pointsOf(FIELD_RADIUS_MM)
        canvas.drawRoundRect(qrLeft - field, qrTop - field, qrLeft + side + field, qrTop + side + field, radius, radius, white)
        val module = side / matrix.size
        for (my in 0 until matrix.size) {
            for (mx in 0 until matrix.size) {
                if (matrix[mx, my]) canvas.drawRect(qrLeft + mx * module, qrTop + my * module, qrLeft + (mx + 1) * module, qrTop + (my + 1) * module, dark)
            }
        }

        // QR-31: black or white, whichever contrasts more with the colour behind.
        val ink = color(LabelColours.textOn(label.colour))
        drawText(canvas, fit(label.title, box(lines.name).width(), box(lines.name).height(), NAME_MIN_PT, bold = true), box(lines.name, left, top), ink)
        lines.details?.let { details -> drawDetails(canvas, label, texts, box(details, left, top), ink) }
        lines.appBand?.let { band -> drawAppBand(canvas, texts, box(band.text, left, top), color(LabelColours.textOn(LabelColours.band(label.colour)))) }
    }

    private fun box(b: TextBox, left: Float = 0f, top: Float = 0f) =
        RectF(left + pointsOf(b.xMm), top + pointsOf(b.topMm), left + pointsOf(b.xMm + b.widthMm), top + pointsOf(b.topMm + b.heightMm))

    /** QR-32: number and type in one line; when they do not fit at the minimum, the type goes first. */
    private fun drawDetails(canvas: Canvas, label: LabelContent, texts: LabelTexts, room: RectF, ink: Int) {
        val type = label.type?.let(texts.typeName)
        val both = listOfNotNull(label.number, type).joinToString(" · ")
        val fitted = fit(both, room.width(), room.height(), DETAILS_MIN_PT, bold = true).let { full ->
            if (full.shortened && label.number != null && type != null) fit(label.number, room.width(), room.height(), DETAILS_MIN_PT, bold = true) else full
        }
        drawText(canvas, fitted, room, ink)
    }

    /** QR-28: the app icon in colour (QR-31) and the two lines "Managed with HiveDirector" and "hivedirector.app". */
    private fun drawAppBand(canvas: Canvas, texts: LabelTexts, room: RectF, ink: Int) {
        val iconSide = if (texts.icon != null) room.height() * 0.8f else 0f
        val gap = if (texts.icon != null) room.height() * 0.15f else 0f
        val width = room.width() - iconSide - gap
        val half = room.height() / 2
        // Both lines in the same size: the smaller of the two that fit.
        val size = minOf(fit(texts.appName, width, half, APP_MIN_PT, bold = true).size, fit(texts.appSite, width, half, APP_MIN_PT, bold = false).size)
        val first = fit(texts.appName, width, size * 1.2f, APP_MIN_PT, bold = true)
        val second = fit(texts.appSite, width, size * 1.2f, APP_MIN_PT, bold = false)
        text.typeface = Typeface.DEFAULT_BOLD
        text.textSize = first.size
        val firstWidth = text.measureText(first.text)
        text.typeface = Typeface.DEFAULT
        text.textSize = second.size
        val textWidth = maxOf(firstWidth, text.measureText(second.text))
        val start = room.centerX() - (iconSide + gap + textWidth) / 2
        texts.icon?.let { icon ->
            val iconTop = room.centerY() - iconSide / 2
            icon.setBounds(start.toInt(), iconTop.toInt(), (start + iconSide).toInt(), (iconTop + iconSide).toInt())
            icon.draw(canvas)
        }
        val textLeft = start + iconSide + gap
        drawText(canvas, first, RectF(textLeft, room.top, textLeft + textWidth, room.top + half), ink, Paint.Align.LEFT, bold = true)
        drawText(canvas, second, RectF(textLeft, room.top + half, textLeft + textWidth, room.bottom), ink, Paint.Align.LEFT, bold = false)
    }

    private fun drawText(canvas: Canvas, fitted: Fitted, room: RectF, ink: Int, align: Paint.Align = Paint.Align.CENTER, bold: Boolean = true) {
        text.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        text.textSize = fitted.size
        text.color = ink
        text.textAlign = align
        val x = if (align == Paint.Align.CENTER) room.centerX() else room.left
        canvas.drawText(fitted.text, x, room.centerY() - (text.ascent() + text.descent()) / 2, text)
        text.textAlign = Paint.Align.CENTER
    }
}

/** The texts and the icon of the labels in the app's language (QR-28, QR-30); [icon] is the app icon in colour. */
class LabelTexts(val appName: String, val appSite: String, val typeName: (HiveTypeLabel) -> String, val icon: Drawable?) {
    companion object {
        val NONE = LabelTexts("", "", { "" }, null)

        fun of(context: Context): LabelTexts = LabelTexts(
            appName = context.getString(R.string.labels_app_name),
            appSite = context.getString(R.string.labels_app_site),
            typeName = { label ->
                when (label) {
                    is HiveTypeLabel.Predefined -> label.name ?: context.getString(label.type.nameRes())
                    is HiveTypeLabel.Own -> label.name
                    HiveTypeLabel.DeletedOwn -> context.getString(UiR.string.core_ui_hive_type_deleted)
                }
            },
            icon = ContextCompat.getDrawable(context, R.drawable.labels_app_icon),
        )
    }
}
