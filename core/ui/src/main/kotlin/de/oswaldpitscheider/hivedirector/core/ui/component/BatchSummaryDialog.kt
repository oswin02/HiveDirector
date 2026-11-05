package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.R

/**
 * TP-23: the summary at the end of a batch of records from a template. [title] says how many were saved, [saved] lists
 * the colonies with a record, [notices] what did not work. "Undo all" is offered while [onUndoAll] is set; afterwards
 * [undone] says what it did and [kept] names the colonies whose record was changed since and stays.
 */
@Composable
fun BatchSummaryDialog(
    title: String,
    saved: List<String>,
    notices: List<String>,
    undone: String?,
    keptTitle: String,
    kept: List<String>,
    onUndoAll: (() -> Unit)?,
    onDone: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                saved.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                if (notices.isNotEmpty()) {
                    notices.forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                undone?.let { Text(it, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp)) }
                if (kept.isNotEmpty()) {
                    Text(keptTitle, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                    kept.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.core_ui_done)) } },
        dismissButton = onUndoAll?.let { undo -> { TextButton(onClick = undo) { Text(stringResource(R.string.core_ui_undo_all)) } } },
    )
}
