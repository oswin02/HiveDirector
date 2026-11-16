package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Books on an item, counts its stock, or changes a booking (ST-03, ST-05). */
@Composable
internal fun StockBookingScreen(
    itemId: UUID,
    id: UUID?,
    onClose: () -> Unit,
    viewModel: StockBookingEditViewModel = hiltViewModel<StockBookingEditViewModel, StockBookingEditViewModel.Factory>(
        key = "stock-booking/$itemId/$id",
        creationCallback = { it.create(itemId, id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val title = if (state.isNew) R.string.stock_booking_new else R.string.stock_booking_edit
    ReadableScaffold(topBar = { AppTopBar(stringResource(title), onBack = onClose) }) { padding ->
        val summary = state.summary
        if (state.loading || summary == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        val unit = stringResource(summary.item.unit.labelRes())
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(summary.item.name, style = MaterialTheme.typography.titleMedium)
            Text(levelText(summary.levelMilli, summary.item.unit), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookingMode.entries.filter { it != BookingMode.COUNT || state.canCount }.forEach { mode ->
                    FilterChip(selected = form.mode == mode, onClick = { viewModel.setMode(mode) }, label = { Text(stringResource(mode.labelRes())) })
                }
            }
            FormTextField(
                label = stringResource(if (form.mode == BookingMode.COUNT) R.string.stock_counted else R.string.stock_quantity, unit),
                value = form.quantity,
                onValueChange = { viewModel.update(form.copy(quantity = it)) },
                error = state.errors[BookingField.QUANTITY]?.let { stringResource(it.messageRes()) },
                keyboardType = KeyboardType.Decimal,
            )
            if (form.mode == BookingMode.COUNT) Text(stringResource(R.string.stock_count_hint, summary.item.name), style = MaterialTheme.typography.bodySmall)
            DateField(
                label = stringResource(R.string.stock_date),
                date = form.date,
                latest = state.today,
                error = state.errors[BookingField.DATE]?.let { stringResource(it.messageRes()) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            DropdownField(
                label = stringResource(R.string.stock_reason),
                options = StockReason.entries.map { it to stringResource(it.labelRes()) },
                selected = form.reason,
                onSelect = { viewModel.update(form.copy(reason = it)) },
            )
            FormTextField(
                label = stringResource(R.string.stock_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.stock_booking_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

private fun BookingMode.labelRes(): Int = when (this) {
    BookingMode.IN -> R.string.stock_mode_in
    BookingMode.OUT -> R.string.stock_mode_out
    BookingMode.COUNT -> R.string.stock_mode_count
}
