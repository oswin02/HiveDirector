package de.oswaldpitscheider.hivedirector.feature.reminders.treatment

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
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.message
import java.util.UUID

@Composable
internal fun TreatmentEditScreen(
    colonyId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: TreatmentEditViewModel = hiltViewModel<TreatmentEditViewModel, TreatmentEditViewModel.Factory>(
        key = "treatment/$colonyId/$id",
        creationCallback = { it.create(colonyId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.reminders_treatment_new else R.string.reminders_treatment_edit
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
            Text(colonyLabel(state.colonyName), style = MaterialTheme.typography.titleMedium)
            TreatmentFields(form, state.today, messages, state.persons, update)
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
            title = { Text(stringResource(R.string.reminders_treatment_delete_title)) },
            text = { Text(stringResource(R.string.reminders_treatment_delete_text)) },
            confirmButton = { TextButton(onClick = viewModel::confirmDelete) { Text(stringResource(UiR.string.core_ui_delete)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(UiR.string.core_ui_cancel)) } },
        )
    }
}

/** The fields of a treatment, shared by the treatment form and the form for many colonies (WA-09). */
@Composable
internal fun TreatmentFields(
    form: TreatmentForm,
    today: LocalDate,
    messages: Map<TreatmentField, String>,
    persons: List<Pair<UUID?, String>>,
    update: (TreatmentForm) -> Unit,
) {
    // RM-14: the start is not in the future. RM-15: the end may be, but not before the start.
    DateField(
        label = stringResource(R.string.reminders_treatment_start),
        date = form.date,
        latest = today,
        error = messages[TreatmentField.DATE],
        onPick = { update(form.copy(date = it)) },
    )
    DateField(
        label = stringResource(R.string.reminders_treatment_end),
        date = form.endDate,
        earliest = form.date,
        error = messages[TreatmentField.END_DATE],
        onPick = { update(form.copy(endDate = it)) },
        onClear = { update(form.copy(endDate = null)) },
    )
    FormTextField(
        label = stringResource(R.string.reminders_treatment_product),
        value = form.product,
        onValueChange = { update(form.copy(product = it)) },
        error = messages[TreatmentField.PRODUCT],
    )
    FormTextField(
        label = stringResource(R.string.reminders_treatment_dose),
        value = form.dose,
        onValueChange = { update(form.copy(dose = it)) },
    )
    // RM-11: empty until the beekeeper enters the value from the label.
    Column {
        FormTextField(
            label = stringResource(R.string.reminders_treatment_withdrawal_days),
            value = form.withdrawalDays,
            onValueChange = { update(form.copy(withdrawalDays = it)) },
            error = messages[TreatmentField.WITHDRAWAL_DAYS],
            wholeNumber = true,
        )
        Text(
            stringResource(R.string.reminders_treatment_withdrawal_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    PersonField(
        label = stringResource(UiR.string.core_ui_person),
        none = stringResource(UiR.string.core_ui_person_none),
        options = persons,
        selected = form.personId,
        onSelect = { update(form.copy(personId = it)) },
    )
    FormTextField(
        label = stringResource(R.string.reminders_treatment_notes),
        value = form.notes,
        onValueChange = { update(form.copy(notes = it)) },
        singleLine = false,
    )
}
