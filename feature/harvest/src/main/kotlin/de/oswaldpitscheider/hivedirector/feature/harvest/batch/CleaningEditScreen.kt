package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.CheckboxRow
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.harvest.R
import java.time.LocalDate
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** HQ-13, HQ-14: records a cleaning of the extraction room, or edits one; [startDate] is the day it is started for. */
@Composable
internal fun CleaningEditScreen(
    id: UUID?,
    startDate: LocalDate?,
    onClose: () -> Unit,
    viewModel: CleaningEditViewModel = hiltViewModel<CleaningEditViewModel, CleaningEditViewModel.Factory>(
        key = "cleaning/$id/$startDate",
        creationCallback = { it.create(id, startDate) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.harvest_cleaning_new else R.string.harvest_cleaning_edit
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
            DateField(
                label = stringResource(R.string.harvest_cleaning_date),
                date = form.date,
                latest = state.today,
                error = state.errors[CleaningField.DATE]?.let { stringResource(UiR.string.core_ui_error_date_future) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            Text(stringResource(R.string.harvest_cleaning_cleaned), style = MaterialTheme.typography.titleMedium)
            CleaningItem.entries.forEach { item ->
                CheckboxRow(
                    label = cleaningItemLabel(item),
                    checked = item in form.cleaned,
                    onCheckedChange = { on -> viewModel.update(form.copy(cleaned = if (on) form.cleaned + item else form.cleaned - item)) },
                )
            }
            FormTextField(
                label = stringResource(R.string.harvest_cleaning_agent),
                value = form.agent,
                onValueChange = { viewModel.update(form.copy(agent = it)) },
                error = state.errors[CleaningField.AGENT]?.let { stringResource(it.qualityMessage()) },
                hint = stringResource(R.string.harvest_cleaning_agent_hint),
                maxLength = 60,
            )
            if (state.agents.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.agents.forEach { agent -> AssistChip(onClick = { viewModel.update(form.copy(agent = agent)) }, label = { Text(agent) }) }
                }
            }
            Text(stringResource(R.string.harvest_cleaning_checked), style = MaterialTheme.typography.titleMedium)
            CleaningCheck.entries.forEach { check ->
                CheckboxRow(
                    label = cleaningCheckLabel(check),
                    checked = check in form.checked,
                    onCheckedChange = { on -> viewModel.update(form.copy(checked = if (on) form.checked + check else form.checked - check)) },
                )
            }
            state.errors[CleaningField.ITEMS]?.let { Text(stringResource(it.qualityMessage()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
            PersonField(
                label = stringResource(UiR.string.core_ui_person),
                none = stringResource(UiR.string.core_ui_person_none),
                options = state.persons,
                selected = form.personId,
                onSelect = { viewModel.update(form.copy(personId = it)) },
            )
            FormTextField(stringResource(R.string.harvest_cleaning_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.harvest_cleaning_delete_title),
            text = stringResource(R.string.harvest_cleaning_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
