package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

class LabelShapeTest {

    private val outline = LabelShape.outline(60f, 65f)

    @Test
    fun `QR-28 each corner has a notch with room for a 10 mm thumbtack head that touches both edges`() {
        val r = LabelShape.NOTCH_DIAMETER_MM / 2
        listOf(r to r, 60 - r to r, r to 65 - r, 60 - r to 65 - r).forEach { (cx, cy) ->
            val nearest = outline.minOf { (x, y) -> hypot(x - cx, y - cy) }
            assertTrue(nearest >= r - 0.01f, "the coloured area stays out of the circle at $cx, $cy: $nearest")
        }
        assertTrue(outline.all { (x, y) -> x in -0.001f..60.001f && y in -0.001f..65.001f })
        // Between the notches the edges are straight and coloured.
        assertTrue(outline.any { (x, y) -> abs(y) < 0.001f && x < 15f } && outline.any { (x, y) -> abs(y) < 0.001f && x > 45f })
    }

    @Test
    fun `QR-28 the notches join the edges with soft curves, without a hard corner`() {
        val closed = outline + outline.first()
        val turns = closed.zipWithNext { a, b -> atan2(b.second - a.second, b.first - a.first) }
            .zipWithNext { a, b -> Math.toDegrees(((b - a + 3 * Math.PI) % (2 * Math.PI) - Math.PI).toDouble()) }
        assertTrue(turns.all { abs(it) < 20.0 }, "largest turn ${turns.maxOf { abs(it) }}°")
    }
}
