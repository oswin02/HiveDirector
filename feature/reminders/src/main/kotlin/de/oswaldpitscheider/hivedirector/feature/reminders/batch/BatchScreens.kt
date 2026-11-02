package de.oswaldpitscheider.hivedirector.feature.reminders.batch

import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.message
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.TreatmentFields
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** WA-09: one treatment form for the selected colonies; a summary says how many were saved. */
@Composable
internal fun BatchTreatmentScreen(
    colonyIds: List<UUID>,
    onClose: () -> Unit,
    viewModel: BatchTreatmentViewModel = hiltViewModel<BatchTreatmentViewModel, BatchTreatmentViewModel.Factory>(
        key = "treatments/$colonyIds",
        creationCallback = { it.create(colonyIds) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.reminders_batch_treatment_title), onBack = onClose) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(pluralStringResource(R.plurals.reminders_batch_for_colonies, state.count, state.count), style = MaterialTheme.typography.titleMedium)
            val messages = state.errors.mapValues { stringResource(it.value.message()) }
            TreatmentFields(state.form, state.today, messages, state.persons, viewModel::update)
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) { Text(stringResource(UiR.string.core_ui_save)) }
        }
    }
    state.saved?.let { saved -> Saved(pluralStringResource(R.plurals.reminders_batch_treatments_saved, saved, saved), onClose) }
}

/** WA-10: one task form for the selected colonies; a summary says how many were created. */
@Composable
internal fun BatchTaskScreen(
    colonyIds: List<UUID>,
    onClose: () -> Unit,
    viewModel: BatchTaskViewModel = hiltViewModel<BatchTaskViewModel, BatchTaskViewModel.Factory>(
        key = "tasks/$colonyIds",
        creationCallback = { it.create(colonyIds) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form = state.form
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.reminders_batch_task_title), onBack = onClose) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(pluralStringResource(R.plurals.reminders_batch_for_colonies, state.count, state.count), style = MaterialTheme.typography.titleMedium)
            FormTextField(
                label = stringResource(R.string.reminders_task_title),
                value = form.title,
                onValueChange = { viewModel.update(form.copy(title = it)) },
                error = state.error?.let { stringResource(it.message()) },
            )
            DateField(label = stringResource(R.string.reminders_task_date), date = form.dueDate, error = null, onPick = { viewModel.update(form.copy(dueDate = it)) })
            PersonField(
                label = stringResource(R.string.reminders_task_person),
                none = stringResource(R.string.reminders_task_anyone),
                options = state.persons,
                selected = form.personId,
                onSelect = { viewModel.update(form.copy(personId = it)) },
            )
            FormTextField(
                label = stringResource(R.string.reminders_task_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            Button(onClick = viewModel::save, modifier = Modifier.fillMaxWidth()) { Text(stringResource(UiR.string.core_ui_save)) }
        }
    }
    state.saved?.let { saved -> Saved(pluralStringResource(R.plurals.reminders_batch_tasks_saved, saved, saved), onClose) }
}

@Composable
private fun Saved(text: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(UiR.string.core_ui_ok)) } },
    )
}
