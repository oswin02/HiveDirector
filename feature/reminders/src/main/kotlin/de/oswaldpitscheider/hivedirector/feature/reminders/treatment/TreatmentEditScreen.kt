package de.oswaldpitscheider.hivedirector.feature.reminders.treatment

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
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.message
import java.time.LocalDate
import java.util.UUID

@Composable
internal fun TreatmentEditScreen(
    colonyId: UUID,
    id: UUID?,
    templateId: UUID?,
    onClose: () -> Unit,
    viewModel: TreatmentEditViewModel = hiltViewModel<TreatmentEditViewModel, TreatmentEditViewModel.Factory>(
        key = "treatment/$colonyId/$id/$templateId",
        creationCallback = { it.create(colonyId, id, templateId) },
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
            TreatmentFields(form, state.today, messages, state.persons, update, purchaseChoices(state), viewModel::pickPurchase)
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.reminders_treatment_delete_title),
            text = stringResource(R.string.reminders_treatment_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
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
    /** TR-03: the purchases to name, "no purchase" first; null where the form has no such choice (the form for many colonies). */
    purchases: List<Pair<UUID?, String>>? = null,
    onPickPurchase: (UUID?) -> Unit = {},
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
    // TR-03: the purchase of the medicine; choosing one fills an empty product.
    if (purchases != null) {
        PickerField(
            label = stringResource(R.string.reminders_treatment_purchase),
            options = purchases,
            selected = form.purchaseId,
            onSelect = onPickPurchase,
        )
    }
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

/** TR-03: "no purchase" and then every purchase as "date · product · batch", newest first. */
@Composable
private fun purchaseChoices(state: TreatmentEditState): List<Pair<UUID?, String>> {
    val dates = rememberDateFormatter()
    val none = stringResource(R.string.reminders_treatment_purchase_none)
    return listOf<Pair<UUID?, String>>(null to none) +
        state.purchases.map { it.meta.id to listOfNotNull(dates.format(it.purchasedOn), it.product, it.batchNumber).joinToString(" · ") }
}
