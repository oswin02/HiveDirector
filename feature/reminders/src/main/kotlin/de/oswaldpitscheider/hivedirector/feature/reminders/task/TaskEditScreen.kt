package de.oswaldpitscheider.hivedirector.feature.reminders.task

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryPickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.message
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import java.util.UUID

@Composable
internal fun TaskEditScreen(
    id: UUID?,
    subject: TaskSubject?,
    onClose: () -> Unit,
    /** RS-09: the name of the series of a task, which opens it; filled in by `:app`. */
    series: @Composable (UUID) -> Unit = {},
    viewModel: TaskEditViewModel = hiltViewModel<TaskEditViewModel, TaskEditViewModel.Factory>(
        key = "task/$id/$subject",
        creationCallback = { it.create(id, subject) },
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
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.rearingSeriesId?.let { series(it) }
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
            // WA-23: first what the task is about, then only the picker of that kind.
            DropdownField(
                label = stringResource(R.string.reminders_task_about),
                options = listOf(
                    TaskAbout.NOTHING to stringResource(R.string.reminders_task_about_nothing),
                    TaskAbout.COLONY to stringResource(R.string.reminders_task_colony),
                    TaskAbout.APIARY to stringResource(R.string.reminders_task_apiary),
                    TaskAbout.CONTAINER to stringResource(R.string.reminders_task_container),
                ),
                selected = form.about,
                onSelect = viewModel::pickAbout,
            )
            when (form.about) {
                TaskAbout.NOTHING -> Unit
                TaskAbout.COLONY -> PickerField(
                    label = stringResource(R.string.reminders_task_colony),
                    options = state.colonies.mapNotNull { (colonyId, name) -> colonyId?.let { it to colonyLabel(name) } },
                    selected = form.colonyId,
                    onSelect = viewModel::pickColony,
                    error = messages[TaskField.SUBJECT],
                )
                // WA-03
                TaskAbout.APIARY -> ApiaryPickerField(
                    label = stringResource(R.string.reminders_task_apiary),
                    options = state.apiaries.mapNotNull { (apiaryId, name) -> apiaryId?.let { it to name } },
                    selected = form.apiaryId,
                    onSelect = viewModel::pickApiary,
                    error = messages[TaskField.SUBJECT],
                )
                // HV-30: one deleted since keeps its place without a name.
                TaskAbout.CONTAINER -> {
                    val deletedContainer = stringResource(R.string.reminders_task_container_deleted)
                    PickerField(
                        label = stringResource(R.string.reminders_task_container),
                        options = state.containers.mapNotNull { (containerId, name) -> containerId?.let { it to (name ?: deletedContainer) } },
                        selected = form.containerId,
                        onSelect = viewModel::pickContainer,
                        error = messages[TaskField.SUBJECT],
                    )
                }
            }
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
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.reminders_task_delete_title),
            text = stringResource(R.string.reminders_task_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
