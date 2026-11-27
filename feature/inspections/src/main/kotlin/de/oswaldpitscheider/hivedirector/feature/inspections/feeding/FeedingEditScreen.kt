package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.PersonField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.component.colonyLabel
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import de.oswaldpitscheider.hivedirector.feature.inspections.R
import de.oswaldpitscheider.hivedirector.feature.inspections.amountLabel
import de.oswaldpitscheider.hivedirector.feature.inspections.label
import de.oswaldpitscheider.hivedirector.feature.inspections.message
import java.util.UUID

/** FD-03 to FD-08: feed given to a colony; a null [id] records a new feeding. */
@Composable
internal fun FeedingEditScreen(
    colonyId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: FeedingEditViewModel = hiltViewModel<FeedingEditViewModel, FeedingEditViewModel.Factory>(
        key = "feeding/$colonyId/$id",
        creationCallback = { it.create(colonyId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val taskTitle = stringResource(R.string.inspections_task_feed_again)
    val title = if (state.isNew) R.string.inspections_feeding_new else R.string.inspections_feeding_edit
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
            FeedingFields(state, viewModel::update)
            FormActions({ viewModel.save(taskTitle) }, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.inspections_feeding_delete_title),
            text = stringResource(R.string.inspections_feeding_delete_text),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

@Composable
private fun FeedingFields(state: FeedingEditState, update: (FeedingForm) -> Unit) {
    val form = state.form
    Text(colonyLabel(state.colonyName), style = MaterialTheme.typography.titleMedium)
    DateField(
        label = stringResource(R.string.inspections_date),
        date = form.date,
        latest = state.today,
        error = state.errors[FeedingField.DATE]?.let { stringResource(it.message()) },
        onPick = { update(form.copy(date = it)) },
    )
    // FD-01: the feed of a fixed list.
    DropdownField(
        label = stringResource(R.string.inspections_feeding_feed),
        options = listOf<Pair<FeedKind?, String>>(null to stringResource(R.string.inspections_feeding_feed_choose)) +
            FeedKind.entries.map { it to stringResource(it.label()) },
        selected = form.feed,
        onSelect = { update(form.copy(feed = it)) },
        error = state.errors[FeedingField.FEED]?.let { stringResource(it.message()) },
    )
    // FD-02: only "other" lets the beekeeper choose the unit.
    if (state.unitChoosable) {
        DropdownField(
            label = stringResource(R.string.inspections_feeding_unit),
            options = FeedUnit.entries.map { it to stringResource(it.amountLabel(), "").trim() },
            selected = form.unit,
            onSelect = { update(form.copy(unit = it)) },
        )
    }
    FormTextField(
        label = stringResource(R.string.inspections_feeding_product),
        value = form.product,
        onValueChange = { update(form.copy(product = it)) },
        error = state.errors[FeedingField.PRODUCT]?.let { stringResource(it.message()) },
        maxLength = Feeding.PRODUCT_MAX_LENGTH,
    )
    FormTextField(
        label = state.unit?.let { stringResource(R.string.inspections_feeding_amount) + " · " + stringResource(it.amountLabel(), "").trim() }
            ?: stringResource(R.string.inspections_feeding_amount),
        value = form.amount,
        onValueChange = { update(form.copy(amount = it)) },
        error = state.errors[FeedingField.AMOUNT]?.let { stringResource(it.message()) },
        keyboardType = KeyboardType.Decimal,
    )
    // FD-06: the task to feed again.
    if (state.offersReminder) {
        SwitchRow(stringResource(R.string.inspections_remind_feed_again), form.remind, { update(form.copy(remind = it)) })
        if (form.remind) {
            FormTextField(
                label = stringResource(R.string.inspections_remind_days),
                value = form.remindDays,
                onValueChange = { update(form.copy(remindDays = it)) },
                error = state.errors[FeedingField.REMIND_DAYS]?.let { stringResource(it.message()) },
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
