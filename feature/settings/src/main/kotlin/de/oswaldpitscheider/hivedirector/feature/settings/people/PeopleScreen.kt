package de.oswaldpitscheider.hivedirector.feature.settings.people

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.settings.R
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** People of the operation (WA-01) and "This is me" for this device (WA-02). */
@Composable
internal fun PeopleScreen(onBack: () -> Unit, viewModel: PeopleViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.settings_people_title), onBack = onBack) {
                IconButton(onClick = viewModel::startAdd) {
                    Icon(painterResource(UiR.drawable.ic_add), stringResource(R.string.settings_people_add))
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding)) {
            item {
                Text(
                    stringResource(R.string.settings_people_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            if (state.people.isEmpty()) item { EmptyMessage(stringResource(R.string.settings_people_empty)) }
            items(state.people, key = { it.id }) { row ->
                ListItem(
                    headlineContent = { Text(row.name) },
                    supportingContent = when {
                        row.isMe -> {
                            { Text(stringResource(R.string.settings_people_me)) }
                        }
                        !row.active -> {
                            { Text(stringResource(R.string.settings_people_inactive)) }
                        }
                        else -> null
                    },
                    modifier = Modifier.clickable { viewModel.startEdit(row.id) },
                )
                HorizontalDivider()
            }
        }
    }
    state.form?.let { form -> PersonDialog(form, viewModel) }
}

@Composable
private fun PersonDialog(form: PersonForm, viewModel: PeopleViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (form.id == null) R.string.settings_people_new else R.string.settings_people_edit)) },
        text = {
            Column {
                FormTextField(
                    label = stringResource(R.string.settings_people_name),
                    value = form.name,
                    onValueChange = { name -> viewModel.edit { it.copy(name = name) } },
                    error = form.error?.let { errorText(it) },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = form.isMe, onCheckedChange = { on -> viewModel.edit { it.copy(isMe = on) } })
                    Text(stringResource(R.string.settings_people_this_is_me), Modifier.weight(1f))
                }
                if (form.id != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.settings_people_active), Modifier.weight(1f))
                        Switch(checked = form.active, onCheckedChange = { on -> viewModel.edit { it.copy(active = on) } })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(R.string.settings_people_save)) } },
        dismissButton = { TextButton(onClick = viewModel::cancel) { Text(stringResource(R.string.settings_people_cancel)) } },
    )
}

@Composable
private fun errorText(error: ValidationError): String = when (error) {
    ValidationError.NAME_TOO_LONG -> stringResource(R.string.settings_people_error_too_long)
    else -> stringResource(R.string.settings_people_error_missing)
}
