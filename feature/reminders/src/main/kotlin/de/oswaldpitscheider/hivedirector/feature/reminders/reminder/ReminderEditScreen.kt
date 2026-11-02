package de.oswaldpitscheider.hivedirector.feature.reminders.reminder

import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.message
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun ReminderEditScreen(
    id: UUID?,
    colonyId: UUID?,
    onClose: () -> Unit,
    viewModel: ReminderEditViewModel = hiltViewModel<ReminderEditViewModel, ReminderEditViewModel.Factory>(
        key = "reminder/$id/$colonyId",
        creationCallback = { it.create(id, colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.reminders_reminder_new else R.string.reminders_reminder_edit
    Scaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        val form = state.form
        val update = viewModel::update
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        val noColony = stringResource(R.string.reminders_reminder_no_colony)
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormTextField(
                label = stringResource(R.string.reminders_reminder_title),
                value = form.title,
                onValueChange = { update(form.copy(title = it)) },
                error = messages[ReminderField.TITLE],
            )
            // RM-20: a reminder is usually for a day ahead, so every date can be picked.
            DateField(
                label = stringResource(R.string.reminders_reminder_date),
                date = form.dueDate,
                error = null,
                onPick = { update(form.copy(dueDate = it)) },
            )
            DropdownField(
                label = stringResource(R.string.reminders_reminder_colony),
                options = state.colonies.map { (colonyId, name) -> colonyId to (if (colonyId == null) noColony else colonyLabel(name)) },
                selected = form.colonyId,
                onSelect = { update(form.copy(colonyId = it)) },
                error = messages[ReminderField.COLONY],
            )
            FormTextField(
                label = stringResource(R.string.reminders_reminder_notes),
                value = form.notes,
                onValueChange = { update(form.copy(notes = it)) },
                singleLine = false,
            )
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(UiR.string.core_ui_save))
            }
            if (!state.isNew) {
                OutlinedButton(onClick = viewModel::requestDelete, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(UiR.string.core_ui_delete))
                }
            }
        }
    }

    if (state.confirmingDelete) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(stringResource(R.string.reminders_reminder_delete_title)) },
            text = { Text(stringResource(R.string.reminders_reminder_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}
