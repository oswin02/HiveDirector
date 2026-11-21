package de.oswaldpitscheider.hivedirector.feature.inspections.combs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.message
import java.util.UUID

/** CB-01 to CB-05: combs and boxes given and taken at a colony; a null [id] records a new one. */
@Composable
internal fun CombChangeEditScreen(
    colonyId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: CombChangeEditViewModel = hiltViewModel<CombChangeEditViewModel, CombChangeEditViewModel.Factory>(
        key = "combs/$colonyId/$id",
        creationCallback = { it.create(colonyId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val taskTitle = stringResource(R.string.inspections_task_cut_drone_brood)
    val title = if (state.isNew) R.string.inspections_combs_new else R.string.inspections_combs_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CombChangeFields(state, viewModel::update)
            FormActions({ viewModel.save(taskTitle) }, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.inspections_combs_delete_title),
            text = stringResource(R.string.inspections_combs_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

@Composable
private fun CombChangeFields(state: CombChangeEditState, update: (CombChangeForm) -> Unit) {
    val form = state.form
    Text(colonyLabel(state.colonyName), style = MaterialTheme.typography.titleMedium)
    DateField(
        label = stringResource(R.string.inspections_date),
        date = form.date,
        latest = state.today,
        error = state.errors[CombChangeField.DATE]?.let { stringResource(it.message()) },
        onPick = { update(form.copy(date = it)) },
    )
    Text(stringResource(R.string.inspections_combs_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    CombRows(form.changes) { update(form.copy(changes = it)) }
    SwitchRow(stringResource(R.string.inspections_drone_brood_cut), form.droneBroodCut, { update(form.copy(droneBroodCut = it)) })
    state.errors[CombChangeField.CHANGES]?.let {
        Text(stringResource(it.message()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
    // CB-04: the task to cut drone brood again before the drones hatch.
    if (state.offersReminder) {
        SwitchRow(stringResource(R.string.inspections_remind_cut_drone_brood), form.remind, { update(form.copy(remind = it)) })
        if (form.remind) {
            FormTextField(
                label = stringResource(R.string.inspections_remind_days),
                value = form.remindDays,
                onValueChange = { update(form.copy(remindDays = it)) },
                error = state.errors[CombChangeField.REMIND_DAYS]?.let { stringResource(it.message()) },
                wholeNumber = true,
            )
        }
    }
    PersonField(
        label = stringResource(UiR.string.core_ui_person),
        none = stringResource(UiR.string.core_ui_person_none),
        options = state.persons,
        selected = form.personId,
        onSelect = { update(form.copy(personId = it)) },
    )
    FormTextField(
        label = stringResource(R.string.inspections_notes),
        value = form.notes,
        onValueChange = { update(form.copy(notes = it)) },
        singleLine = false,
    )
}
