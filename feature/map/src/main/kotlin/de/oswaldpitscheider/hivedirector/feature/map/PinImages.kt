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
 * The pictures of the pins (AM-05, AM-14). The kinds differ by shape and sign, not only by colour: an apiary is a dot,
 * one with something to do a diamond with "!", merged apiaries a ring with their number. A weather station is a small
 * hollow square, a chosen one a filled square with a check mark, merged stations a square with their number and a check
 * mark when a chosen one is among them. An apiary shown for orientation among stations is a hexagon. The name stands
 * below, the shape in the middle of the picture, so it lies on the position.
 */
internal object PinImages {
    private const val RADIUS = 12f
    private val HONEY = Color.rgb(0x8A, 0x5A, 0x00)
    private val ALERT = Color.rgb(0xB3, 0x26, 0x1E)
    private val STATION = Color.rgb(0x1D, 0x4E, 0x89)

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
        val radius = RADIUS * density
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
        if (pin.kind == PinKind.STATION) drawStation(canvas, pin, x, y, density) else drawApiary(canvas, pin, x, y, density)
        if (label != null) {
            val top = y + half
            val back = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0xE6, 0xFF, 0xFF, 0xFF) }
            canvas.drawRoundRect(RectF(0f, top, width, top + labelHeight), 4 * density, 4 * density, back)
            canvas.drawText(label, x, top + labelHeight / 2 - (text.ascent() + text.descent()) / 2, text)
        }
        return bitmap
    }

    private fun drawApiary(canvas: Canvas, pin: MapPin, x: Float, y: Float, density: Float) {
        val radius = RADIUS * density
        val fill = fill(if (pin.flagged) ALERT else HONEY)
        val edge = edge(Color.WHITE, density)
        val shape = Path().apply {
            when {
                pin.kind == PinKind.APIARY_PLACE -> hexagon(x, y, radius)
                pin.flagged -> {
                    moveTo(x, y - radius)
                    lineTo(x + radius, y)
                    lineTo(x, y + radius)
                    lineTo(x - radius, y)
                    close()
                }
                else -> addCircle(x, y, if (pin.cluster) radius else radius * 0.75f, Path.Direction.CW)
            }
        }
        canvas.drawPath(shape, fill)
        canvas.drawPath(shape, edge)
        if (pin.cluster) canvas.drawCircle(x, y, radius * 0.75f, edge)
        val inside = when {
            pin.cluster -> if (pin.flagged) "${pin.label}!" else pin.label
            pin.flagged -> "!"
            else -> null
        }
        if (inside != null) drawSign(canvas, inside, x, y, density)
    }

    private fun drawStation(canvas: Canvas, pin: MapPin, x: Float, y: Float, density: Float) {
        val radius = RADIUS * density
        when {
            pin.cluster -> {
                square(canvas, x, y, radius, fill(STATION), edge(Color.WHITE, density))
                drawSign(canvas, if (pin.flagged) "${pin.label}\u2713" else pin.label, x, y, density)
            }
            pin.flagged -> {
                square(canvas, x, y, radius, fill(STATION), edge(Color.WHITE, density))
                val check = Path().apply {
                    moveTo(x - radius * 0.55f, y)
                    lineTo(x - radius * 0.15f, y + radius * 0.4f)
                    lineTo(x + radius * 0.6f, y - radius * 0.45f)
                }
                canvas.drawPath(check, edge(Color.WHITE, density).apply { strokeWidth = 3 * density })
            }
            // Hollow, so the map shows through and the station stays quiet beside the chosen ones.
            else -> square(canvas, x, y, radius * 0.6f, edge(Color.WHITE, density).apply { strokeWidth = 6 * density }, edge(STATION, density).apply { strokeWidth = 3 * density })
        }
    }

    private fun square(canvas: Canvas, x: Float, y: Float, half: Float, first: Paint, second: Paint) {
        canvas.drawRect(x - half, y - half, x + half, y + half, first)
        canvas.drawRect(x - half, y - half, x + half, y + half, second)
    }

    private fun Path.hexagon(x: Float, y: Float, radius: Float) {
        // Pointed at the top, like a cell of a comb.
        val side = radius * 0.866f
        moveTo(x, y - radius)
        lineTo(x + side, y - radius / 2)
        lineTo(x + side, y + radius / 2)
        lineTo(x, y + radius)
        lineTo(x - side, y + radius / 2)
        lineTo(x - side, y - radius / 2)
        close()
    }

    private fun fill(colour: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colour }

    private fun edge(colour: Int, density: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colour
        style = Paint.Style.STROKE
        strokeWidth = 2 * density
    }

    /** The number or sign inside a shape. */
    private fun drawSign(canvas: Canvas, text: String, x: Float, y: Float, density: Float) {
        val sign = labelPaint(density).apply {
            color = Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textSize = 11 * density
        }
        canvas.drawText(text, x, y - (sign.ascent() + sign.descent()) / 2, sign)
    }
}
