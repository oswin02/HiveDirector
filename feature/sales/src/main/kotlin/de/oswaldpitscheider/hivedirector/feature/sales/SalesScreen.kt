package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.DropdownField
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.time.format.DateTimeFormatter
import java.util.UUID

/** SA-07, BU-13: the sales of a month with their total and customer, and the sum of the month. */
@Composable
internal fun SalesScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (UUID) -> Unit,
    onProducts: () -> Unit,
    onCustomers: () -> Unit,
    onStock: () -> Unit,
    onOpenSync: () -> Unit,
    viewModel: SalesListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val monthFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val dates = rememberDateFormatter()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.sales_title), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.folderMissing) {
                item {
                    Column {
                        Text(stringResource(R.string.sales_folder_missing), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onOpenSync) { Text(stringResource(R.string.sales_folder_connect)) }
                    }
                }
            }
            item { Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sales_add)) } }
            item { OutlinedButton(onClick = onStock, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sales_stock)) } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onProducts, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.sales_products)) }
                    OutlinedButton(onClick = onCustomers, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.sales_customers)) }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = viewModel::previous) { Text("‹ " + stringResource(R.string.sales_previous)) }
                    Text(monthFormat.format(state.month), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = viewModel::next, enabled = state.canGoNext) { Text(stringResource(R.string.sales_next) + " ›") }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.sales_sum), style = MaterialTheme.typography.titleMedium)
                    Text(formatEuro(state.sumCents), style = MaterialTheme.typography.titleMedium)
                }
            }
            if (state.customers.isNotEmpty()) {
                item {
                    val all = stringResource(R.string.sales_filter_all)
                    DropdownField(
                        label = stringResource(R.string.sales_filter_customer),
                        options = listOf<Pair<UUID?, String>>(null to all) + state.customers,
                        selected = state.customerId,
                        onSelect = viewModel::setCustomer,
                    )
                }
            }
            if (!state.any) item { EmptyMessage(stringResource(R.string.sales_empty)) }
            items(state.rows, key = { it.id }) { row ->
                Column(Modifier.clickable { onOpen(row.id) }) {
                    ListItem(
                        headlineContent = {
                            Text(
                                row.customerName ?: stringResource(if (row.customerDeleted) R.string.sales_customer_deleted else R.string.sales_no_customer),
                            )
                        },
                        supportingContent = { Text(dates.format(row.date) + " · " + pluralStringResource(R.plurals.sales_line_count, row.lineCount, row.lineCount)) },
                        trailingContent = { Text(formatEuro(row.totalCents), style = MaterialTheme.typography.titleSmall) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
