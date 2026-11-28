package de.oswaldpitscheider.hivedirector.feature.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import kotlin.math.max
import kotlin.math.min

/**
 * The pictures of the pins (AM-05). The kinds differ by shape and sign, not only by colour: a marker is a dot, one with
 * something to do a diamond with "!", merged markers a ring with their number. The name stands below, the shape in the
 * middle of the picture, so it lies on the position.
 */
internal object PinImages {
    private val HONEY = Color.rgb(0x8A, 0x5A, 0x00)
    private val ALERT = Color.rgb(0xB3, 0x26, 0x1E)

    /** The room in pixels between the outer positions of a fitted view and its edges. */
    data class FitPadding(val horizontal: Int, val vertical: Int)

    /** AM-04: room for half of the widest label at the sides, but never more than a quarter of the view. */
    fun fitPadding(labels: List<String>, density: Float, viewWidth: Int): FitPadding {
        val text = labelPaint(density)
        val widest = labels.maxOfOrNull(text::measureText) ?: 0f
        val base = 48 * density
        val side = max(base, widest / 2 + 12 * density)
        return FitPadding(min(side.toInt(), viewWidth / 4), base.toInt())
    }

    private fun labelPaint(density: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 13 * density
        textAlign = Paint.Align.CENTER
    }

    fun draw(pin: MapPin, density: Float): Bitmap {
        val radius = 12 * density
        val text = labelPaint(density)
        val label = pin.label.takeUnless { pin.cluster || it.isEmpty() }
        val labelHeight = 18 * density
        val half = radius + 2 * density
        val width = max(2 * half, (label?.let(text::measureText) ?: 0f) + 8 * density)
        // As much room above the shape as the label takes below it.
        val height = 2 * half + if (label != null) 2 * labelHeight else 0f
        val bitmap = createBitmap(width.toInt() + 1, height.toInt() + 1)
        val canvas = Canvas(bitmap)
        val x = width / 2
        val y = height / 2
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (pin.flagged) ALERT else HONEY }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2 * density
        }
        val shape = Path().apply {
            if (pin.flagged) {
                moveTo(x, y - radius)
                lineTo(x + radius, y)
                lineTo(x, y + radius)
                lineTo(x - radius, y)
                close()
            } else {
                addCircle(x, y, if (pin.cluster) radius else radius * 0.75f, Path.Direction.CW)
            }
        }
        canvas.drawPath(shape, fill)
        canvas.drawPath(shape, edge)
        if (pin.cluster) canvas.drawCircle(x, y, radius * 0.75f, edge)
        val sign = Paint(text).apply {
            color = Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textSize = 11 * density
        }
        val inside = when {
            pin.cluster -> if (pin.flagged) "${pin.label}!" else pin.label
            pin.flagged -> "!"
            else -> null
        }
        if (inside != null) canvas.drawText(inside, x, y - (sign.ascent() + sign.descent()) / 2, sign)
        if (label != null) {
            val top = y + half
            val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0xE6, 0xFF, 0xFF, 0xFF) }
            canvas.drawRoundRect(RectF(0f, top, width, top + labelHeight), 4 * density, 4 * density, back)
            canvas.drawText(label, x, top + labelHeight / 2 - (text.ascent() + text.descent()) / 2, text)
        }
        return bitmap
    }
}
