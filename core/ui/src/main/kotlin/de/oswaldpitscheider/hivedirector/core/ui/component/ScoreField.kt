package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.format.scoreText

/**
 * A score from 1 to 4 with a described scale (BT-02, BT-06): the scores 4 to 1 on the left, the description of each on
 * its right, so the meaning stands next to the score while the beekeeper picks. Between two scores sits a smaller point
 * for the half step. One tap on a line or a point picks it, a tap on the chosen one removes it ("not assessed").
 *
 * [halves] is the score in half points, 2 to 8, or null. [descriptions] are the four texts, for the score 4 down to 1.
 */
@Composable
fun ScoreField(
    label: String,
    descriptions: List<String>,
    halves: Int?,
    onChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    require(descriptions.size == SCORES.size) { "Four descriptions are needed" }
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 4.dp))
        SCORES.forEachIndexed { index, score ->
            ScoreLine(score, descriptions[index], selected = halves == score * 2, onClick = { onChange(ScoreSteps.pick(halves, score * 2)) })
            if (score > 1) {
                val between = score * 2 - 1
                HalfPoint(between, selected = halves == between, onClick = { onChange(ScoreSteps.pick(halves, between)) })
            }
        }
        if (error != null) Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun ScoreLine(score: Int, description: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (selected) colors.secondaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
        modifier = Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Marker(selected, size = 28.dp) { Text("$score", style = MaterialTheme.typography.labelLarge) }
            Text(description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

/** The smaller point of a half step between two lines; the whole strip is tappable and is read as its score, "3.5". */
@Composable
private fun HalfPoint(halves: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = scoreText(halves) }
            .padding(horizontal = 12.dp),
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { Marker(selected, size = 14.dp) {} }
    }
}

@Composable
private fun Marker(selected: Boolean, size: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surface,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = BorderStroke(1.5.dp, if (selected) colors.primary else colors.outline),
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

private val SCORES = listOf(4, 3, 2, 1)

/** The steps of a [ScoreField] on half points (2 to 8). */
internal object ScoreSteps {
    /** The tap on [target]: removes it when it is already chosen, otherwise picks it. */
    fun pick(current: Int?, target: Int): Int? = if (current == target) null else target
}
