package de.oswaldpitscheider.hivedirector.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import de.oswaldpitscheider.hivedirector.core.ui.component.ApiaryPickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.TimeField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.LocalDate
import java.util.UUID

private enum class About { NOTHING, APIARY, COLONY }

/** CA-01, CA-02: the form of an event; a null [id] creates one starting on [day] or else today. */
@Composable
internal fun EventEditScreen(
    id: UUID?,
    day: LocalDate?,
    onClose: () -> Unit,
    viewModel: EventEditViewModel = hiltViewModel<EventEditViewModel, EventEditViewModel.Factory>(
        key = "event/$id/$day",
        creationCallback = { it.create(id, day) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.calendar_event_new else R.string.calendar_event_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val update = viewModel::update
        val messages = state.errors.mapValues { stringResource(it.value.message()) }
        // The kind of subject is chosen first; a saved event starts on its own kind.
        var about by rememberSaveable { mutableStateOf(if (form.apiaryId != null) About.APIARY else if (form.colonyId != null) About.COLONY else About.NOTHING) }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormTextField(
                label = stringResource(R.string.calendar_event_title),
                value = form.title,
                onValueChange = { update(form.copy(title = it)) },
                error = messages[EventField.TITLE],
            )
            // CA-01: an event may lie in the past or the future, so every day can be picked.
            DateField(
                label = stringResource(R.string.calendar_event_start_date),
                date = form.startDate,
                error = null,
                onPick = { update(form.copy(startDate = it)) },
            )
            DateField(
                label = stringResource(R.string.calendar_event_end_date),
                date = form.endDate,
                error = messages[EventField.END_DATE],
                onPick = { update(form.copy(endDate = it)) },
                onClear = { update(form.copy(endDate = null)) },
            )
            TimeField(
                label = stringResource(R.string.calendar_event_start_time),
                time = form.startTime,
                onPick = { update(form.copy(startTime = it)) },
                onClear = { update(form.copy(startTime = null)) },
            )
            DropdownField(
                label = stringResource(R.string.calendar_event_about),
                options = listOf(
                    About.NOTHING to stringResource(R.string.calendar_event_about_nothing),
                    About.APIARY to stringResource(R.string.calendar_event_apiary),
                    About.COLONY to stringResource(R.string.calendar_event_colony),
                ),
                selected = about,
                onSelect = {
                    about = it
                    if (it != About.APIARY) viewModel.pickApiary(null)
                    if (it != About.COLONY) viewModel.pickColony(null)
                },
            )
            when (about) {
                About.NOTHING -> Unit
                About.APIARY -> ApiaryPickerField(
                    label = stringResource(R.string.calendar_event_apiary),
                    options = state.apiaries,
                    selected = form.apiaryId,
                    onSelect = viewModel::pickApiary,
                    error = messages[EventField.SUBJECT],
                )
                About.COLONY -> PickerField(
                    label = stringResource(R.string.calendar_event_colony),
                    options = state.colonies.map { (colonyId, name) -> colonyId to colonyLabel(name) },
                    selected = form.colonyId,
                    onSelect = viewModel::pickColony,
                    error = messages[EventField.SUBJECT],
                )
            }
            FormTextField(
                label = stringResource(R.string.calendar_event_notes),
                value = form.notes,
                onValueChange = { update(form.copy(notes = it)) },
                singleLine = false,
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.calendar_event_delete_title),
            text = stringResource(R.string.calendar_event_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
