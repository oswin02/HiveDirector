package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.StockHistoryLine
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** ST-04, ST-11, ST-12: an item with its stock and history, and what can be done with it. */
@Composable
internal fun StockItemScreen(
    id: UUID,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onBook: () -> Unit,
    onOpenBooking: (UUID) -> Unit,
    onOpenFilling: (batchId: UUID, fillingId: UUID) -> Unit,
    viewModel: StockItemViewModel = hiltViewModel<StockItemViewModel, StockItemViewModel.Factory>(
        key = "stock-item/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    val summary = state.summary
    ReadableScaffold(topBar = { AppTopBar(summary?.item?.name.orEmpty(), onBack = onClose) }) { padding ->
        if (state.loading || summary == null) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val item = summary.item
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.stock_item_stock), style = MaterialTheme.typography.titleSmall)
            Text(
                levelText(summary.levelMilli, item.unit),
                style = MaterialTheme.typography.headlineMedium,
                color = if (summary.negative || summary.low) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            // ST-08: no work is blocked, the screen only says that a booking may be missing.
            if (summary.negative) Text(stringResource(R.string.stock_negative_hint), color = MaterialTheme.colorScheme.error)
            val details = listOfNotNull(
                stringResource(item.kind.labelRes()),
                item.minimumMilli?.let { stringResource(R.string.stock_minimum, levelText(it, item.unit)) },
                item.place?.let { stringResource(R.string.stock_place, it) },
                stringResource(R.string.stock_inactive).takeIf { !item.active },
            )
            Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            item.notes?.let { Text(it) }
            Button(onClick = onBook, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.stock_item_book)) }
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text(stringResource(UiR.string.core_ui_edit)) }
            OutlinedButton(onClick = { viewModel.setActive(!item.active) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (item.active) R.string.stock_item_make_inactive else R.string.stock_item_make_active))
            }
            OutlinedButton(onClick = viewModel::requestDelete, modifier = Modifier.fillMaxWidth()) { Text(stringResource(UiR.string.core_ui_delete)) }

            Text(stringResource(R.string.stock_item_history), style = MaterialTheme.typography.titleMedium)
            if (state.history.isEmpty()) Text(stringResource(R.string.stock_item_history_empty))
            state.history.forEach { line -> HistoryRow(line, item.unit, onOpenBooking, onOpenFilling) }
        }
    }
    state.confirmingDeleteBookings?.let { bookings ->
        ConfirmDeleteDialog(
            text = stringResource(R.string.stock_delete_text, bookings),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }
}

@Composable
private fun HistoryRow(
    line: StockHistoryLine,
    unit: de.oswaldpitscheider.hivedirector.core.model.StockUnit,
    onOpenBooking: (UUID) -> Unit,
    onOpenFilling: (UUID, UUID) -> Unit,
) {
    val dates = rememberDateFormatter()
    val (date, quantity, source, open) = when (val entry = line.entry) {
        // ST-12: a booking an expense made is changed and deleted with the expense, so it is not opened here.
        is StockEntry.Manual -> Row4(
            entry.booking.date, entry.booking.quantityMilli,
            if (line.fromExpense) stringResource(R.string.stock_history_from_expense) else stringResource(entry.booking.reason.labelRes()),
            { onOpenBooking(entry.booking.meta.id) }.takeIf { !line.fromExpense },
        )
        is StockEntry.Filling -> Row4(
            entry.filling.date, entry.quantityMilli,
            line.batchCode?.let { stringResource(R.string.stock_history_filling, it) } ?: stringResource(R.string.stock_history_filling_unknown),
            { onOpenFilling(entry.filling.batchId, entry.filling.meta.id) },
        )
    }
    Column(if (open != null) Modifier.clickable(onClick = open) else Modifier) {
        ListItem(
            headlineContent = { Text(source) },
            supportingContent = { Text(dates.format(date)) },
            trailingContent = {
                Text((if (quantity > 0) "+" else "") + levelText(quantity, unit), style = MaterialTheme.typography.titleSmall)
            },
        )
        HorizontalDivider()
    }
}

private data class Row4(val date: java.time.LocalDate, val quantityMilli: Int, val source: String, val open: (() -> Unit)?)
