package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.model.calculation.ChartScale

/** One group of bars: a label under it and one value per series. */
data class BarGroup(val label: String, val values: List<Long>)

/**
 * EV-09: bars drawn by the app, without a library, in the colours of the theme, so dark mode stays readable. [series]
 * names the colours when there are several; [description] is read by screen readers, the table next to the chart has the numbers.
 */
@Composable
fun BarChart(groups: List<BarGroup>, description: String, series: List<String> = emptyList(), axisLabel: (Long) -> String = { it.toString() }) {
    val colors = chartColors()
    val ticks = ChartScale.ticks(groups.maxOfOrNull { it.values.maxOrNull() ?: 0L } ?: 0L)
    val axis = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth().semantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.height(160.dp), verticalArrangement = Arrangement.SpaceBetween) {
                ticks.reversed().forEach { Text(axisLabel(it), style = MaterialTheme.typography.labelSmall) }
            }
            Canvas(Modifier.weight(1f).height(160.dp)) {
                ticks.forEach { tick ->
                    val y = size.height * (1f - ChartScale.fraction(tick, ticks))
                    drawLine(axis, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                if (groups.isEmpty()) return@Canvas
                val slot = size.width / groups.size
                val seriesCount = groups.maxOf { it.values.size }.coerceAtLeast(1)
                val bar = (slot * 0.7f) / seriesCount
                groups.forEachIndexed { g, group ->
                    group.values.forEachIndexed { s, value ->
                        val height = size.height * ChartScale.fraction(value, ticks)
                        drawRect(colors[s % colors.size], Offset(g * slot + slot * 0.15f + s * bar, size.height - height), Size(bar, height))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 36.dp)) {
            groups.forEach { Text(it.label, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
        }
        Legend(series, colors)
    }
}

/** EV-09: a line of values per label; a null value leaves a gap (no colonies in that winter). */
@Composable
fun LineChart(points: List<Pair<String, Long?>>, description: String, axisLabel: (Long) -> String = { it.toString() }) {
    val color = chartColors().first()
    val ticks = ChartScale.ticks(points.maxOfOrNull { it.second ?: 0L } ?: 0L)
    val axis = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth().semantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.height(160.dp), verticalArrangement = Arrangement.SpaceBetween) {
                ticks.reversed().forEach { Text(axisLabel(it), style = MaterialTheme.typography.labelSmall) }
            }
            Canvas(Modifier.weight(1f).height(160.dp)) {
                ticks.forEach { tick ->
                    val y = size.height * (1f - ChartScale.fraction(tick, ticks))
                    drawLine(axis, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                if (points.isEmpty()) return@Canvas
                val slot = size.width / points.size
                val at = points.mapIndexed { i, p -> p.second?.let { Offset(i * slot + slot / 2, size.height * (1f - ChartScale.fraction(it, ticks))) } }
                // Neighbours with a value are joined; a gap breaks the line.
                at.zipWithNext().forEach { (a, b) -> if (a != null && b != null) drawLine(color, a, b, strokeWidth = 4f) }
                at.filterNotNull().forEach { drawCircle(color, 6f, it) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 36.dp)) {
            points.forEach { Text(it.first, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
        }
    }
}

@Composable
private fun chartColors(): List<Color> = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)

@Composable
private fun Legend(names: List<String>, colors: List<Color>) {
    if (names.size < 2) return
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        names.forEachIndexed { i, name ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.size(12.dp).background(colors[i % colors.size])) {}
                Text(name, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/**
 * A table of text rows next to a chart or on its own; the first row is the header in bold. The first column holds the
 * name and is wider, the other columns hold numbers under short headers (docs/05-ui/ui-patterns.md).
 */
@Composable
fun DataTable(rows: List<List<String>>, modifier: Modifier = Modifier) {
    Column(modifier) {
        rows.forEachIndexed { index, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { column, text ->
                    Text(
                        text,
                        modifier = Modifier.weight(if (column == 0) 2f else 1f),
                        fontWeight = if (index == 0) FontWeight.Bold else null,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
