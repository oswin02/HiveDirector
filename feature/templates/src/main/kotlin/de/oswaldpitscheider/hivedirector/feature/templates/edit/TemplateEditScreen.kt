package de.oswaldpitscheider.hivedirector.feature.templates.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.templates.R
import de.oswaldpitscheider.hivedirector.feature.templates.amountLabel
import de.oswaldpitscheider.hivedirector.feature.templates.label
import de.oswaldpitscheider.hivedirector.feature.templates.message
import java.util.UUID

/** TP-01 to TP-04: a template's kind (new templates only), name, quick action mark and the fields of its kind. */
@Composable
internal fun TemplateEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    inspectionFields: @Composable (InspectionTemplateInput, (InspectionTemplateInput) -> Unit) -> Unit,
    viewModel: TemplateEditViewModel = hiltViewModel<TemplateEditViewModel, TemplateEditViewModel.Factory>(
        key = "template/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }

    val title = if (state.isNew) R.string.templates_new else R.string.templates_edit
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
            if (state.canChangeKind) {
                KindPicker(form.kind) { update(form.copy(kind = it)) }
            } else {
                Text(stringResource(form.kind.label()), style = MaterialTheme.typography.titleMedium)
            }
            FormTextField(
                label = stringResource(R.string.templates_name),
                value = form.name,
                onValueChange = { update(form.copy(name = it)) },
                error = messages[TemplateField.NAME],
                maxLength = Template.NAME_MAX_LENGTH,
            )
            Column {
                SwitchRow(stringResource(R.string.templates_quick_action), form.quickAction, { update(form.copy(quickAction = it)) })
                Text(
                    stringResource(R.string.templates_quick_action_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (form.kind) {
                TemplateKind.TREATMENT -> TreatmentFields(form, messages, update)
                TemplateKind.TASK -> TaskFields(form, state.persons, messages, update)
                TemplateKind.INSPECTION -> {
                    inspectionFields(form.inspection) { update(form.copy(inspection = it)) }
                    messages[TemplateField.INSPECTION]?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                TemplateKind.FEEDING -> FeedingFields(state, messages, update)
            }
            FormTextField(
                label = stringResource(R.string.templates_notes),
                value = form.notes,
                onValueChange = { update(form.copy(notes = it)) },
                singleLine = false,
            )
            FormActions(viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }

    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.templates_delete_title),
            text = stringResource(R.string.templates_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

@Composable
private fun KindPicker(kind: TemplateKind, onPick: (TemplateKind) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        TemplateKind.entries.forEachIndexed { index, entry ->
            SegmentedButton(
                selected = entry == kind,
                onClick = { onPick(entry) },
                shape = SegmentedButtonDefaults.itemShape(index, TemplateKind.entries.size),
                label = { Text(stringResource(entry.label())) },
            )
        }
    }
}

/** TP-02: the withdrawal days start empty and come from the product label (ADR 0043). */
@Composable
private fun TreatmentFields(form: TemplateForm, messages: Map<TemplateField, String>, update: (TemplateForm) -> Unit) {
    FormTextField(
        label = stringResource(R.string.templates_product),
        value = form.product,
        onValueChange = { update(form.copy(product = it)) },
        error = messages[TemplateField.PRODUCT],
    )
    FormTextField(
        label = stringResource(R.string.templates_dose),
        value = form.dose,
        onValueChange = { update(form.copy(dose = it)) },
    )
    FormTextField(
        label = stringResource(R.string.templates_length_days),
        value = form.lengthDays,
        onValueChange = { update(form.copy(lengthDays = it)) },
        error = messages[TemplateField.LENGTH_DAYS],
        wholeNumber = true,
        hint = stringResource(R.string.templates_length_days_hint),
    )
    FormTextField(
        label = stringResource(R.string.templates_withdrawal_days),
        value = form.withdrawalDays,
        onValueChange = { update(form.copy(withdrawalDays = it)) },
        error = messages[TemplateField.WITHDRAWAL_DAYS],
        wholeNumber = true,
        hint = stringResource(R.string.templates_withdrawal_days_hint),
    )
}

/** TP-03. */
@Composable
private fun TaskFields(
    form: TemplateForm,
    persons: List<Pair<UUID?, String>>,
    messages: Map<TemplateField, String>,
    update: (TemplateForm) -> Unit,
) {
    FormTextField(
        label = stringResource(R.string.templates_task_title),
        value = form.title,
        onValueChange = { update(form.copy(title = it)) },
        error = messages[TemplateField.TITLE],
    )
    FormTextField(
        label = stringResource(R.string.templates_due_in_days),
        value = form.dueInDays,
        onValueChange = { update(form.copy(dueInDays = it)) },
        error = messages[TemplateField.DUE_IN_DAYS],
        wholeNumber = true,
    )
    PersonField(
        label = stringResource(R.string.templates_person),
        none = stringResource(R.string.templates_anyone),
        options = persons,
        selected = form.personId,
        onSelect = { update(form.copy(personId = it)) },
    )
}

/** FD-12: the feed, for "other" its unit, the product and the amount. */
@Composable
private fun FeedingFields(state: TemplateEditState, messages: Map<TemplateField, String>, update: (TemplateForm) -> Unit) {
    val form = state.form
    DropdownField(
        label = stringResource(R.string.templates_feed),
        options = listOf<Pair<FeedKind?, String>>(null to stringResource(R.string.templates_feed_choose)) +
            FeedKind.entries.map { it to stringResource(it.label()) },
        selected = form.feed,
        onSelect = { update(form.copy(feed = it)) },
        error = messages[TemplateField.FEED],
    )
    if (state.unitChoosable) {
        DropdownField(
            label = stringResource(R.string.templates_feed_unit),
            options = FeedUnit.entries.map { it to stringResource(it.label()) },
            selected = form.feedUnit,
            onSelect = { update(form.copy(feedUnit = it)) },
        )
    }
    FormTextField(
        label = stringResource(R.string.templates_feed_product),
        value = form.product,
        onValueChange = { update(form.copy(product = it)) },
        error = messages[TemplateField.PRODUCT],
        maxLength = Feeding.PRODUCT_MAX_LENGTH,
    )
    FormTextField(
        label = stringResource(state.unit?.amountLabel() ?: R.string.templates_feed_amount),
        value = form.amount,
        onValueChange = { update(form.copy(amount = it)) },
        error = messages[TemplateField.AMOUNT],
        keyboardType = KeyboardType.Decimal,
    )
}
