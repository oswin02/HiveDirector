package de.oswaldpitscheider.hivedirector.core.model.calculation

import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * QR-48, ADR 0059: the honeycomb in the coloured area of a label, as polylines in millimetres from the label's top
 * left corner. Cells are pointed at the top and bottom. Each row adds the zigzag along its top and its upright edges,
 * so every edge comes once; the pattern reaches a cell beyond the label, which clips it.
 */
object HoneycombPattern {
    /** From side to side, like a natural worker cell. */
    const val CELL_MM = 5.4f

    const val LINE_MM = 0.4f

    fun lines(widthMm: Float, heightMm: Float, cellMm: Float = CELL_MM): List<List<Pair<Float, Float>>> {
        val side = cellMm / sqrt(3f)
        val rowStep = side * 1.5f
        val half = cellMm / 2
        val columns = -1..ceil(widthMm / cellMm).toInt() + 1
        val rows = -1..ceil(heightMm / rowStep).toInt() + 1
        return rows.flatMap { row ->
            val y = row * rowStep
            val offset = if (Math.floorMod(row, 2) == 1) half else 0f
            fun centre(column: Int) = column * cellMm + offset
            val zigzag = columns.flatMap { c -> listOf(centre(c) - half to y - side / 2, centre(c) to y - side) } +
                listOf(centre(columns.last) + half to y - side / 2)
            val uprights = (columns.map { centre(it) - half } + (centre(columns.last) + half))
                .map { x -> listOf(x to y - side / 2, x to y + side / 2) }
            listOf(zigzag) + uprights
        }
    }
}
