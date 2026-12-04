package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.R

/** Test tag of the symbol of a [WarningText]. */
const val WARNING_ICON_TAG = "warning_icon"

/**
 * LF-24: a warning that does not stop saving, such as more sold than on stock. Tertiary colour with a symbol, never the error
 * colour, and the shared sentence that saving stays possible. A page, where nothing is saved, switches the sentence off with
 * [savingNote].
 */
@Composable
fun WarningText(text: String, modifier: Modifier = Modifier, savingNote: Boolean = true) {
    val colour = MaterialTheme.colorScheme.tertiary
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Icon(painterResource(R.drawable.ic_warning), contentDescription = null, tint = colour, modifier = Modifier.size(20.dp).testTag(WARNING_ICON_TAG))
        val shown = if (savingNote) "$text " + stringResource(R.string.core_ui_warning_saving_possible) else text
        Text(shown, color = colour, style = MaterialTheme.typography.bodyMedium)
    }
}

/** LF-25: a lasting hint at the top of the start page of an area: one line in the normal text colour and one action. */
@Composable
fun HintRow(text: String, action: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) { Text(action) }
    }
}
