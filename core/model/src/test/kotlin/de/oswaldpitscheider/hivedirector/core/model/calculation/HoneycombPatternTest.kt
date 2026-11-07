package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

class HoneycombPatternTest {

    private val lines = HoneycombPattern.lines(widthMm = 60f, heightMm = 65f)
    private val segments = lines.flatMap { it.zipWithNext() }

    @Test
    fun `QR-48 every edge is the side of a cell 5,4 mm from side to side`() {
        val side = HoneycombPattern.CELL_MM / sqrt(3f)

        segments.forEach { (a, b) -> assertEquals(side, hypot(b.first - a.first, b.second - a.second), 0.001f) }
    }

    @Test
    fun `QR-48 the upright edges of a row lie 5,4 mm apart`() {
        val upright = segments.filter { (a, b) -> a.first == b.first }.map { it.first }
        val row = upright.filter { it.second == upright.first().second }.map { it.first }.sorted()

        row.zipWithNext().forEach { (left, right) -> assertEquals(HoneycombPattern.CELL_MM, right - left, 0.001f) }
    }

    @Test
    fun `QR-48 the pattern reaches beyond every edge of the label`() {
        val xs = segments.flatMap { listOf(it.first.first, it.second.first) }
        val ys = segments.flatMap { listOf(it.first.second, it.second.second) }

        assertTrue(xs.min() <= 0f && xs.max() >= 60f)
        assertTrue(ys.min() <= 0f && ys.max() >= 65f)
    }

    @Test
    fun `QR-48 no edge is drawn twice`() {
        fun key(p: Pair<Float, Float>) = (p.first * 100).roundToInt() to (p.second * 100).roundToInt()
        val keys = segments.map { (a, b) -> setOf(key(a), key(b)) }

        assertEquals(keys.size, keys.toSet().size)
    }
}
