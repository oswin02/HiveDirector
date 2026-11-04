package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.R

/** Save at the end of a form, with Delete below it when [onDelete] is given, i.e. for a record that exists. */
@Composable
fun FormActions(onSave: () -> Unit, onDelete: (() -> Unit)? = null, saveEnabled: Boolean = true) {
    Button(onClick = onSave, enabled = saveEnabled, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.core_ui_save))
    }
    if (onDelete != null) {
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.core_ui_delete))
        }
    }
}
