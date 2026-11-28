package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.calculation.ChartScale
import java.time.LocalDate
import java.time.format.TextStyle


/**
 * One line of a [CourseChart]: a value per slot of the year (366, by month and day), null where there is none. A thin
 * line is an earlier year.
 */
data class CourseLine(val values: List<Double?>, val thin: Boolean)

private const val SLOTS = 366
private const val LEAP_YEAR = 2024

/**
 * GD-18: the course of a value over a year as lines in the colours of the theme, with a dashed line at [threshold].
 * Tapping or dragging picks a day ([onSelect] gets its slot, [selectedSlot] is marked). The numbers of the picked day
 * are shown by the caller next to the chart; [description] is read by screen readers.
 */
@Composable
fun CourseChart(
    lines: List<CourseLine>,
    threshold: Double,
    selectedSlot: Int?,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val current = MaterialTheme.colorScheme.primary
    val earlier = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
    val limit = MaterialTheme.colorScheme.secondary
    val axis = MaterialTheme.colorScheme.outlineVariant
    val marker = MaterialTheme.colorScheme.onSurfaceVariant
    val highest = maxOf(threshold, lines.maxOfOrNull { line -> line.values.maxOfOrNull { it ?: 0.0 } ?: 0.0 } ?: 0.0)
    val ticks = ChartScale.ticks(Math.ceil(highest).toLong())
    val top = ticks.last().toFloat()
    val locale = LocalLocale.current.platformLocale
    Column(modifier.fillMaxWidth().semantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().height(200.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.height(200.dp), verticalArrangement = Arrangement.SpaceBetween) {
                ticks.reversed().forEach { Text(it.toString(), style = MaterialTheme.typography.labelSmall) }
            }
            Canvas(
                Modifier.weight(1f).height(200.dp)
                    .pointerInput(Unit) { detectTapGestures { onSelect(slotAt(it.x, size.width.toFloat())) } }
                    .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> onSelect(slotAt(change.position.x, size.width.toFloat())) } },
            ) {
                ticks.forEach { tick ->
                    val y = size.height * (1f - tick / top)
                    drawLine(axis, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                val yOf = { value: Double -> size.height * (1f - (value.toFloat() / top).coerceIn(0f, 1f)) }
                val xOf = { slot: Int -> size.width * (slot + 0.5f) / SLOTS }
                val limitY = yOf(threshold)
                drawLine(limit, Offset(0f, limitY), Offset(size.width, limitY), strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f)))
                // Earlier years first, so the current year lies on top.
                lines.sortedByDescending { it.thin }.forEach { line -> drawLine(line, if (line.thin) earlier else current, xOf, yOf) }
                if (selectedSlot != null) {
                    drawLine(marker, Offset(xOf(selectedSlot), 0f), Offset(xOf(selectedSlot), size.height), strokeWidth = 2f)
                    lines.firstOrNull { !it.thin }?.values?.getOrNull(selectedSlot)?.let { drawCircle(current, 8f, Offset(xOf(selectedSlot), yOf(it))) }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(start = 36.dp)) {
            Row(Modifier.fillMaxWidth()) {
                (1..12).forEach { month ->
                    val days = LocalDate.of(LEAP_YEAR, month, 1).lengthOfMonth()
                    Text(
                        LocalDate.of(LEAP_YEAR, month, 1).month.getDisplayName(TextStyle.NARROW, locale),
                        Modifier.weight(days.toFloat()),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun slotAt(x: Float, width: Float): Int = ((x / width) * SLOTS).toInt().coerceIn(0, SLOTS - 1)

/** Joins neighbouring slots with a value; a gap breaks the line. */
private fun DrawScope.drawLine(line: CourseLine, color: Color, xOf: (Int) -> Float, yOf: (Double) -> Float) {
    val width = if (line.thin) 2.5f else 5f
    line.values.zipWithNext().forEachIndexed { slot, (a, b) ->
        if (a != null && b != null) {
            drawLine(color, Offset(xOf(slot), yOf(a)), Offset(xOf(slot + 1), yOf(b)), strokeWidth = width)
        }
    }
    // A single day on its own is a point.
    line.values.forEachIndexed { slot, value ->
        val alone = value != null && line.values.getOrNull(slot - 1) == null && line.values.getOrNull(slot + 1) == null
        if (alone) drawCircle(color, width, Offset(xOf(slot), yOf(value!!)))
    }
}
