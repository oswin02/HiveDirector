package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.oswaldpitscheider.hivedirector.core.ui.R

/** More choices than this open a searchable list instead of a dropdown (LO-12). */
const val PICKER_SEARCH_FROM = 16

/**
 * LO-12: picks one of [options] (value to label). With up to 15 choices a plain dropdown; with more, a dialog with a
 * search field and a list that builds only its visible rows, so a field with 1500 hives opens at once.
 */
@Composable
fun <T> PickerField(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, error: String? = null) {
    if (options.size < PICKER_SEARCH_FROM) {
        DropdownField(label, options, selected, onSelect, error)
        return
    }
    var open by remember { mutableStateOf(false) }
    // A read-only field reports no clicks; its presses open the list.
    val presses = remember { MutableInteractionSource() }
    LaunchedEffect(presses) {
        presses.interactions.collect { if (it is PressInteraction.Release) open = true }
    }
    OutlinedTextField(
        value = options.find { it.first == selected }?.second.orEmpty(),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
        interactionSource = presses,
    )
    if (open) {
        SearchableListDialog(label, options, onPick = { value ->
            onSelect(value)
            open = false
        }, onDismiss = { open = false })
    }
}

/** LO-12, LO-13: a dialog to pick one of many [options], with a search field and a list that builds only its visible rows. */
@Composable
fun <T> SearchableListDialog(label: String, options: List<Pair<T, String>>, onPick: (T) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = remember(query, options) { if (query.isBlank()) options else options.filter { it.second.contains(query.trim(), ignoreCase = true) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            Column {
                SearchField(query, { query = it })
                LazyColumn(Modifier.heightIn(max = 400.dp).padding(top = 8.dp)) {
                    items(shown, key = { it.second + it.first.hashCode() }) { (value, text) ->
                        ListItem(headlineContent = { Text(text) }, modifier = Modifier.clickable { onPick(value) })
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.core_ui_cancel)) } },
    )
}
