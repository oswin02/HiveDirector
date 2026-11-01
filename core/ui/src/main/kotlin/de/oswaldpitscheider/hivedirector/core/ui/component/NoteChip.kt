package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The colour roles of a [NoteChip]: urgent, current, good, or neutral (LF-05, LF-07). */
enum class NoteTone { ERROR, PRIMARY, TERTIARY, NEUTRAL }

/** The container and content colour of a [NoteTone], for chips and other marks of the same meaning. */
@Composable
fun NoteTone.colors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        NoteTone.ERROR -> scheme.errorContainer to scheme.onErrorContainer
        NoteTone.PRIMARY -> scheme.primaryContainer to scheme.onPrimaryContainer
        NoteTone.TERTIARY -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        NoteTone.NEUTRAL -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
    }
}

/** A small rounded note, e.g. "Withdrawal period until 12 Nov" or a date. */
@Composable
fun NoteChip(text: String, tone: NoteTone, modifier: Modifier = Modifier) {
    val (container, content) = tone.colors()
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}
