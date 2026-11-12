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
import androidx.core.graphics.withClip
import androidx.core.graphics.withRotation
import android.text.TextPaint
import android.text.TextUtils
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneycombPattern
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLines
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import java.io.OutputStream

/**
 * Writes the labels as a PDF of A4 pages (QR-10, QR-15): each label filled with its type colour (QR-37) with notches
 * for thumbtacks, a honeycomb pattern (QR-48) and a thin cutting frame (QR-17, QR-28), the number, the name, the QR code on a white field, the type and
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

    const val NUMBER_MIN_PT = 8f
    const val NAME_MIN_PT = 6.5f
    const val TYPE_MIN_PT = 6.5f
    const val APP_MIN_PT = 5.5f

    private const val FIELD_RADIUS_MM = 2f

    /** QR-48: the plain label colour around each letter, on each side. */
    private const val HALO_MM = 0.5f

    private val cut = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.5f
        color = Color.GRAY
    }
    private val fill = Paint().apply {
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val honeycomb = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = mmToPoints(HoneycombPattern.LINE_MM)
        strokeJoin = Paint.Join.ROUND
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
        // QR-28: a label with a name that differs from the number shows the number on top and the name below it.
        val lines = LabelLines.place(rect.widthMm, rect.heightMm, name = label.number != null, type = label.type != null, appLine = label.appLine && texts.appName.isNotEmpty())

        // QR-28, QR-37: the type colour with a notch for a thumbtack at each corner; white behind it.
        val shape = Path()
        LabelShape.outline(rect.widthMm.toFloat(), rect.heightMm.toFloat()).forEachIndexed { i, (px, py) ->
            if (i == 0) shape.moveTo(x(px), y(py)) else shape.lineTo(x(px), y(py))
        }
        shape.close()
        canvas.withClip(shape) {
            fill.color = color(label.colour)
            canvas.drawRect(left, top, left + points(rect.widthMm), top + points(rect.heightMm), fill)
            // QR-48: the honeycomb in the colour of the band; the band and the QR field cover it.
            val cells = Path()
            HoneycombPattern.lines(rect.widthMm.toFloat(), rect.heightMm.toFloat()).forEach { line ->
                line.forEachIndexed { i, (px, py) -> if (i == 0) cells.moveTo(x(px), y(py)) else cells.lineTo(x(px), y(py)) }
            }
            honeycomb.color = color(LabelColours.band(label.colour))
            canvas.drawPath(cells, honeycomb)
            lines.appBand?.let { band ->
                fill.color = color(LabelColours.band(label.colour))
                canvas.drawRect(left, y(band.topMm), left + points(rect.widthMm), top + points(rect.heightMm), fill)
            }
        }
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

        // QR-31: black or white, whichever contrasts more with the colour behind; QR-48: a halo of the plain colour
        // keeps the honeycomb away from the letters.
        val ink = color(LabelColours.textOn(label.colour))
        val halo = color(label.colour)
        drawLine(canvas, label.number ?: label.title, box(lines.number, left, top), NUMBER_MIN_PT, ink, halo)
        lines.name?.let { name -> drawLine(canvas, label.title, box(name, left, top), NAME_MIN_PT, ink, halo) }
        val type = label.type?.let(texts.typeName)
        if (type != null) lines.type?.let { strip -> drawStrip(canvas, type, box(strip, left, top), ink, halo) }
        lines.appBand?.let { band -> drawAppBand(canvas, texts, box(band.text, left, top), color(LabelColours.textOn(LabelColours.band(label.colour)))) }
    }

    private fun box(b: TextBox, left: Float = 0f, top: Float = 0f) =
        RectF(left + pointsOf(b.xMm), top + pointsOf(b.topMm), left + pointsOf(b.xMm + b.widthMm), top + pointsOf(b.topMm + b.heightMm))

    /** QR-32: one line in the largest size that fits its room, not below [min]. */
    private fun drawLine(canvas: Canvas, value: String, room: RectF, min: Float, ink: Int, halo: Int) =
        drawText(canvas, fit(value, room.width(), room.height(), min, bold = true), room, ink, halo = halo)

    /** QR-28: the type along the left edge, small and read from the bottom to the top. */
    private fun drawStrip(canvas: Canvas, value: String, strip: RectF, ink: Int, halo: Int) {
        val cx = strip.centerX()
        val cy = strip.centerY()
        // Laid out as a line of the strip's length, then turned a quarter back.
        val line = RectF(cx - strip.height() / 2, cy - strip.width() / 2, cx + strip.height() / 2, cy + strip.width() / 2)
        val fitted = fit(value, line.width(), line.height(), TYPE_MIN_PT, bold = false)
        canvas.withRotation(-90f, cx, cy) {
            drawText(canvas, fitted, line, ink, bold = false, halo = halo)
        }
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

    /** [halo]: drawn around the letters first, in this colour (QR-48); null for none. */
    private fun drawText(canvas: Canvas, fitted: Fitted, room: RectF, ink: Int, align: Paint.Align = Paint.Align.CENTER, bold: Boolean = true, halo: Int? = null) {
        text.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        text.textSize = fitted.size
        text.textAlign = align
        val x = if (align == Paint.Align.CENTER) room.centerX() else room.left
        val baseline = room.centerY() - (text.ascent() + text.descent()) / 2
        if (halo != null) {
            text.color = halo
            text.style = Paint.Style.STROKE
            text.strokeJoin = Paint.Join.ROUND
            text.strokeWidth = mmToPoints(HALO_MM) * 2
            canvas.drawText(fitted.text, x, baseline, text)
            text.style = Paint.Style.FILL
        }
        text.color = ink
        canvas.drawText(fitted.text, x, baseline, text)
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
