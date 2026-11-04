package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** Asks before an action: [confirmLabel] runs [onConfirm], Cancel or tapping outside runs [onDismiss]. */
@Composable
fun ConfirmDialog(
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = title?.let { { Text(it) } },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.core_ui_cancel)) } },
    )
}

/** Asks before deleting, with Delete and Cancel. */
@Composable
fun ConfirmDeleteDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit, title: String? = null) =
    ConfirmDialog(text, stringResource(R.string.core_ui_delete), onConfirm, onDismiss, title)

/** A message the user only acknowledges with OK. */
@Composable
fun NoticeDialog(text: String, onDismiss: () -> Unit, title: String? = null) =
    NoticeDialog(onDismiss, title) { Text(text) }

/** A message the user only acknowledges with OK, for content that is more than plain text. */
@Composable
fun NoticeDialog(onDismiss: () -> Unit, title: String? = null, content: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = title?.let { { Text(it) } },
        text = content,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.core_ui_ok)) } },
    )
}
