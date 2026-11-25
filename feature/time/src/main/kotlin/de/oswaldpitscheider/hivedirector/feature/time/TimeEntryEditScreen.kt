package de.oswaldpitscheider.hivedirector.feature.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Records working time, or edits an entry (TT-01 to TT-03, TT-06). */
@Composable
internal fun TimeEntryEditScreen(
    route: TimeEntryEditRoute,
    onClose: () -> Unit,
    viewModel: TimeEntryEditViewModel = hiltViewModel<TimeEntryEditViewModel, TimeEntryEditViewModel.Factory>(
        key = "time/${route.id}/${route.fromTimer}/${route.minutes}",
        creationCallback = { it.create(route.id, route.prefill()) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = if (state.isNew) R.string.time_new else R.string.time_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isNew) {
                DropdownField(
                    label = stringResource(UiR.string.core_ui_person),
                    options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.time_person_choose)) + state.personOptions,
                    selected = form.personId,
                    onSelect = { viewModel.update(form.copy(personId = it)) },
                    error = if (state.personMissing) stringResource(R.string.time_person_missing) else null,
                )
            }
            DateField(
                label = stringResource(R.string.time_date),
                date = form.date,
                latest = state.today,
                error = state.errors[TimeField.DATE]?.let { stringResource(R.string.time_error_date_future) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FormTextField(
                    label = stringResource(R.string.time_hours),
                    value = form.hours,
                    onValueChange = { viewModel.update(form.copy(hours = it.filter(Char::isDigit).take(2))) },
                    modifier = Modifier.weight(1f),
                    wholeNumber = true,
                    error = state.errors[TimeField.DURATION]?.let { "" },
                )
                FormTextField(
                    label = stringResource(R.string.time_minutes),
                    value = form.minutes,
                    onValueChange = { viewModel.update(form.copy(minutes = it.filter(Char::isDigit).take(4))) },
                    modifier = Modifier.weight(1f),
                    wholeNumber = true,
                )
            }
            state.errors[TimeField.DURATION]?.let { Text(stringResource(R.string.time_error_duration), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            DropdownField(
                label = stringResource(R.string.time_activity),
                options = listOf<Pair<ActivityType?, String>>(null to stringResource(R.string.time_activity_choose)) +
                    ActivityType.entries.map { it to stringResource(activityLabel(it)) },
                selected = form.activity,
                onSelect = { viewModel.update(form.copy(activity = it)) },
                error = state.errors[TimeField.ACTIVITY]?.let { stringResource(R.string.time_error_activity) },
            )
            PickerField(
                label = stringResource(R.string.time_subject),
                options = listOf<Pair<TimeSubject, String>>(TimeSubject.None to stringResource(R.string.time_subject_none)) + state.subjects,
                selected = form.subject,
                onSelect = { viewModel.update(form.copy(subject = it)) },
            )
            FormTextField(stringResource(R.string.time_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            if (state.readOnly) {
                Text(stringResource(R.string.time_read_only), style = MaterialTheme.typography.bodyMedium)
            } else {
                FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
            }
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.time_delete_title),
            text = stringResource(R.string.time_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
