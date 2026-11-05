package de.oswaldpitscheider.hivedirector.core.model.calculation

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The outline of the coloured area of a label (QR-28, ADR 0049): at each corner a notch for a thumbtack, a circle of
 * [NOTCH_DIAMETER_MM] touching both edges, with the corner behind it left white. Where the circle meets an edge, a
 * small curve of [SOFT_MM] joins them, so there is no hard corner. Pure, so it is tested on the JVM.
 */
object LabelShape {
    /** The head of a common thumbtack. */
    const val NOTCH_DIAMETER_MM = 10f

    const val SOFT_MM = 2.4f

    private const val STEPS = 24

    /** The points of the outline, in mm from the label's top left corner, going round once. */
    fun outline(widthMm: Float, heightMm: Float): List<Pair<Float, Float>> {
        val corner = corner()
        val topLeft = corner
        val bottomLeft = corner.map { (x, y) -> x to heightMm - y }.reversed()
        val bottomRight = corner.map { (x, y) -> widthMm - x to heightMm - y }
        val topRight = corner.map { (x, y) -> widthMm - x to y }.reversed()
        return topLeft + bottomLeft + bottomRight + topRight
    }

    /** The top left notch, from the top edge to the left edge. */
    private fun corner(): List<Pair<Float, Float>> {
        val r = NOTCH_DIAMETER_MM / 2
        val f = SOFT_MM
        // The small curve touches the top edge and the circle from outside: its centre is r + f from the circle's.
        val fx = r + sqrt(4 * r * f)
        val toCircle = atan2(r - f, r - fx)
        val soft = arc(fx, f, f, -PI / 2, toCircle - 2 * PI)
        val start = atan2(f - r, fx - r)
        val notch = arc(r, r, r, start.toDouble(), PI / 2 - start)
        val mirrored = soft.map { (x, y) -> y to x }.reversed()
        return soft + notch.drop(1).dropLast(1) + mirrored
    }

    private fun arc(cx: Float, cy: Float, radius: Float, from: Double, to: Double): List<Pair<Float, Float>> =
        (0..STEPS).map { i ->
            val angle = from + (to - from) * i / STEPS
            (cx + radius * cos(angle)).toFloat() to (cy + radius * sin(angle)).toFloat()
        }
}
