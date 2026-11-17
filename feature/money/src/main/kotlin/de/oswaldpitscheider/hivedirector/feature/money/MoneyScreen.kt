package de.oswaldpitscheider.hivedirector.feature.money

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import de.oswaldpitscheider.hivedirector.core.ui.state.ProgressNote
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.UUID

/** MO-06, MO-10, BU-13: the bookings of a month with income, expenses and result. */
@Composable
internal fun MoneyScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    /** MO-07: a sale in the list opens as a sale, from the sales feature. */
    onOpenSale: (UUID) -> Unit,
    onSubcategories: () -> Unit,
    onOpenSync: () -> Unit,
    viewModel: MoneyListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // MO-09: the finished file goes to the share sheet, once; a failure says so.
    LaunchedEffect(state.shareAddress) {
        state.shareAddress?.let { path ->
            context.startActivity(CacheFileSharing.shareFile(context, "money", File(path), "application/zip"))
            viewModel.shared()
        }
    }
    LaunchedEffect(state.exportFailed) {
        if (state.exportFailed) {
            Toast.makeText(context, R.string.money_export_failed, Toast.LENGTH_LONG).show()
            viewModel.exportFailedShown()
        }
    }
    val monthFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val dates = rememberDateFormatter()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.money_title), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // BU-13: the bookings stay on this phone until the business folder is connected.
            if (state.folderMissing) {
                item {
                    Column {
                        Text(stringResource(R.string.money_folder_missing), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onOpenSync) { Text(stringResource(R.string.money_folder_connect)) }
                    }
                }
            }
            item { Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.money_add)) } }
            item { OutlinedButton(onClick = onSubcategories, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.money_subcategories)) } }
            item { OutlinedButton(onClick = viewModel::startExport, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.money_export)) } }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = viewModel::previous) { Text("‹ " + stringResource(R.string.money_previous)) }
                    Text(monthFormat.format(state.month), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = viewModel::next, enabled = state.canGoNext) { Text(stringResource(R.string.money_next) + " ›") }
                }
            }
            item { Sums(state) }
            item { Filters(state, viewModel) }
            when {
                !state.any -> item { EmptyMessage(stringResource(R.string.money_empty)) }
                state.rows.isEmpty() -> item { EmptyMessage(stringResource(R.string.money_no_match)) }
            }
            items(state.rows, key = { it.id }) { row -> BookingItem(row, dates, onOpen = { if (row.isSale) onOpenSale(row.id) else onOpen(row.id) }) }
            // MO-10: what the app is for, and what it is not.
            item { Text(stringResource(R.string.money_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
    state.export?.let { ExportDialogContent(it, state.exporting, viewModel) }
}

/** MO-09: the choice of the period of the export, with two dates for a free one. */
@Composable
private fun ExportDialogContent(dialog: ExportDialog, exporting: Boolean, viewModel: MoneyListViewModel) {
    val period = dialog.period
    AlertDialog(
        onDismissRequest = viewModel::cancelExport,
        title = { Text(stringResource(R.string.money_export_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ExportKind.entries.forEach { kind ->
                        FilterChip(selected = dialog.kind == kind, onClick = { viewModel.setExportKind(kind) }, label = { Text(stringResource(kind.labelRes())) })
                    }
                }
                if (dialog.kind == ExportKind.RANGE) {
                    DateField(stringResource(R.string.money_export_from), dialog.from, error = null, onPick = { viewModel.setExportRange(it, dialog.to) })
                    DateField(stringResource(R.string.money_export_to), dialog.to, error = null, onPick = { viewModel.setExportRange(dialog.from, it) })
                }
                if (period != null) {
                    Text(stringResource(R.string.money_export_period, period.from.toString(), period.to.toString()), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(stringResource(R.string.money_export_range_invalid), color = MaterialTheme.colorScheme.error)
                }
                if (exporting) ProgressNote(stringResource(R.string.money_export_working))
            }
        },
        confirmButton = { TextButton(onClick = viewModel::runExport, enabled = period != null && !exporting) { Text(stringResource(R.string.money_export_run)) } },
        dismissButton = { TextButton(onClick = viewModel::cancelExport) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}

private fun ExportKind.labelRes(): Int = when (this) {
    ExportKind.MONTH -> R.string.money_export_month
    ExportKind.QUARTER -> R.string.money_export_quarter
    ExportKind.YEAR -> R.string.money_export_year
    ExportKind.RANGE -> R.string.money_export_range
}

@Composable
private fun Sums(state: MoneyListState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SumRow(R.string.money_income, state.sums.incomeCents)
        SumRow(R.string.money_expenses, state.sums.expenseCents)
        HorizontalDivider()
        SumRow(R.string.money_result, state.sums.resultCents, strong = true)
    }
}

@Composable
private fun SumRow(label: Int, cents: Long, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label), style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
        Text(
            formatEuro(cents),
            style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = if (strong && cents < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun Filters(state: MoneyListState, viewModel: MoneyListViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = state.type == null, onClick = { viewModel.setType(null) }, label = { Text(stringResource(R.string.money_all)) })
            BookingType.entries.forEach { type ->
                FilterChip(selected = state.type == type, onClick = { viewModel.setType(type) }, label = { Text(stringResource(type.labelRes())) })
            }
        }
        // A category is offered for the chosen type, or for both while no type is chosen.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            BookingCategory.entries.filter { state.type == null || it.type == state.type }.forEach { CategoryChip(it, state, viewModel) }
        }
    }
}

@Composable
private fun CategoryChip(category: BookingCategory, state: MoneyListState, viewModel: MoneyListViewModel) {
    FilterChip(
        selected = state.category == category,
        onClick = { viewModel.setCategory(if (state.category == category) null else category) },
        label = { Text(stringResource(category.labelRes())) },
    )
}

@Composable
private fun BookingItem(row: BookingRow, dates: DateTimeFormatter, onOpen: () -> Unit) {
    Column(Modifier.clickable(onClick = onOpen)) {
        ListItem(
            headlineContent = { Text(listOfNotNull(stringResource(row.category.labelRes()), row.subcategory, stringResource(R.string.money_sale_marker).takeIf { row.isSale }).joinToString(" · ")) },
            supportingContent = { Text(listOfNotNull(dates.format(row.date), row.description).joinToString(" · ")) },
            trailingContent = {
                val sign = if (row.type == BookingType.INCOME) "+" else "−"
                Text(sign + formatEuro(row.amountCents), style = MaterialTheme.typography.titleSmall)
            },
        )
        HorizontalDivider()
    }
}
