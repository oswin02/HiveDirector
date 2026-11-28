package de.oswaldpitscheider.hivedirector.core.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import de.oswaldpitscheider.hivedirector.core.ui.R
import java.util.UUID

/** LO-06: a search field that filters a list while typing, with a button to clear it. */
@Composable
fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.core_ui_search)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            { IconButton(onClick = { onQueryChange("") }) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.core_ui_clear)) } }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.fillMaxWidth(),
    )
}

/** LO-06, LO-10: limits a list to one apiary; "All apiaries" shows everything. Shown only with more than one apiary. */
@Composable
fun ApiaryFilterField(apiaries: List<Pair<UUID, String>>, selected: UUID?, onSelect: (UUID?) -> Unit) {
    if (apiaries.size < 2) return
    ApiaryPickerField(
        label = stringResource(R.string.core_ui_apiary),
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.core_ui_all_apiaries)) + apiaries,
        selected = selected,
        onSelect = onSelect,
    )
}
