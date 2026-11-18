package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Adds an item, or changes one (ST-01 to ST-03). */
@Composable
internal fun StockItemEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: StockItemEditViewModel = hiltViewModel<StockItemEditViewModel, StockItemEditViewModel.Factory>(
        key = "stock-item-edit/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = if (state.isNew) R.string.stock_item_new else R.string.stock_item_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormTextField(
                label = stringResource(R.string.stock_name),
                value = form.name,
                onValueChange = { viewModel.update(form.copy(name = it)) },
                error = state.errors[StockItemField.NAME]?.let { stringResource(it.messageRes()) },
                maxLength = StockItem.NAME_MAX_LENGTH,
            )
            DropdownField(
                label = stringResource(R.string.stock_kind),
                options = StockKind.entries.map { it to stringResource(it.labelRes()) },
                selected = form.kind,
                onSelect = { viewModel.update(form.copy(kind = it)) },
                error = state.errors[StockItemField.KIND]?.let { stringResource(it.messageRes()) },
            )
            DropdownField(
                label = stringResource(R.string.stock_unit),
                options = StockUnit.entries.map { it to stringResource(it.labelRes()) },
                selected = form.unit,
                onSelect = { viewModel.update(form.copy(unit = it)) },
                error = state.errors[StockItemField.UNIT]?.let { stringResource(it.messageRes()) },
            )
            FormTextField(
                label = stringResource(R.string.stock_minimum_field),
                value = form.minimum,
                onValueChange = { viewModel.update(form.copy(minimum = it)) },
                error = state.errors[StockItemField.MINIMUM]?.let { stringResource(it.messageRes()) },
                keyboardType = KeyboardType.Decimal,
            )
            FormTextField(
                label = stringResource(R.string.stock_place_field),
                value = form.place,
                onValueChange = { viewModel.update(form.copy(place = it)) },
                error = state.errors[StockItemField.PLACE]?.let { stringResource(it.messageRes()) },
                maxLength = StockItem.PLACE_MAX_LENGTH,
            )
            FormTextField(
                label = stringResource(R.string.stock_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            if (!state.isNew) SwitchRow(stringResource(R.string.stock_active), form.active, { viewModel.update(form.copy(active = it)) })
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    // ST-12, LF-13: deleting asks first and names the bookings that go with the item.
    state.confirmingDeleteBookings?.let { bookings ->
        ConfirmDeleteDialog(
            text = stringResource(R.string.stock_delete_text, bookings),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}
