package de.oswaldpitscheider.hivedirector.feature.reminders.task

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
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
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.message
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

@Composable
internal fun TaskEditScreen(
    id: UUID?,
    colonyId: UUID?,
    onClose: () -> Unit,
    viewModel: TaskEditViewModel = hiltViewModel<TaskEditViewModel, TaskEditViewModel.Factory>(
        key = "task/$id/$colonyId",
        creationCallback = { it.create(id, colonyId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.reminders_task_new else R.string.reminders_task_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        val noColony = stringResource(R.string.reminders_task_no_colony)
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormTextField(
                label = stringResource(R.string.reminders_task_title),
                value = form.title,
                onValueChange = { update(form.copy(title = it)) },
                error = messages[TaskField.TITLE],
            )
            // RM-20: a task is usually for a day ahead, so every date can be picked.
            DateField(
                label = stringResource(R.string.reminders_task_date),
                date = form.dueDate,
                error = null,
                onPick = { update(form.copy(dueDate = it)) },
            )
            PickerField(
                label = stringResource(R.string.reminders_task_colony),
                options = state.colonies.map { (colonyId, name) -> colonyId to (if (colonyId == null) noColony else colonyLabel(name)) },
                selected = form.colonyId,
                onSelect = viewModel::pickColony,
                error = messages[TaskField.COLONY],
            )
            // WA-03: a task names a colony or an apiary.
            val noApiary = stringResource(R.string.reminders_task_no_apiary)
            PickerField(
                label = stringResource(R.string.reminders_task_apiary),
                options = state.apiaries.map { (apiaryId, name) -> apiaryId to (if (apiaryId == null) noApiary else name) },
                selected = form.apiaryId,
                onSelect = viewModel::pickApiary,
            )
            PersonField(
                label = stringResource(R.string.reminders_task_person),
                none = stringResource(R.string.reminders_task_anyone),
                options = state.persons,
                selected = form.personId,
                onSelect = { update(form.copy(personId = it)) },
            )
            FormTextField(
                label = stringResource(R.string.reminders_task_notes),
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
            title = { Text(stringResource(R.string.reminders_task_delete_title)) },
            text = { Text(stringResource(R.string.reminders_task_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}
