package de.oswaldpitscheider.hivedirector.feature.sales

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.calculation.Csv
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ShareAction
import de.oswaldpitscheider.hivedirector.core.ui.component.ShareFormat
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.share.CacheFileSharing
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.io.IOException
import java.util.UUID

/** SA-11, SA-12: the stock, the sales and the corrections of a batch, and the CSV for the authorities. */
@Composable
internal fun BatchSalesScreen(
    batchId: UUID,
    onBack: () -> Unit,
    onCorrection: (UUID?) -> Unit,
    onOpenSale: (UUID) -> Unit,
    /** SA-11: the batch in the honey harvest. */
    onOpenHarvestBatch: () -> Unit,
    /** SA-08: a filling without a jar size. */
    onOpenFilling: (UUID) -> Unit,
    viewModel: BatchSalesViewModel = hiltViewModel<BatchSalesViewModel, BatchSalesViewModel.Factory>(
        key = "batch/$batchId",
        creationCallback = { it.create(batchId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val dates = rememberDateFormatter()
    val labels = CsvLabels(
        header = listOf(R.string.csv_date, R.string.csv_customer, R.string.csv_address, R.string.csv_product, R.string.csv_quantity, R.string.csv_batch).map(resources::getString),
        jars = { resources.getQuantityString(R.plurals.sales_jars_count, it, it) },
        kilos = { resources.getString(R.string.sales_kilograms_value, it) },
        deleted = resources.getString(R.string.csv_deleted),
    )
    // SA-12: the file goes to the share sheet, once.
    LaunchedEffect(state.export) {
        state.export?.let { export ->
            try {
                context.startActivity(CacheFileSharing.shareIntent(context, "sales", export.fileName, "text/csv") { out -> out.write(Csv.fileBytes(export.csv)) })
                viewModel.shared()
            } catch (e: IOException) {
                viewModel.exportFailed(e)
                Toast.makeText(context, R.string.batch_export_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    ReadableScaffold(
        topBar = {
            AppTopBar(stringResource(R.string.batch_title, state.stock?.batch?.code.orEmpty()), onBack = onBack) {
                ShareAction(ShareFormat.CSV, onClick = { viewModel.export(labels) })
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.stock?.let { stock ->
                item { Text(stringResource(R.string.batch_stock), style = MaterialTheme.typography.titleMedium) }
                item { Text(stockLine(stock.looseGrams, stock.jars, stock.unknownSizeJars)) }
                item { StockExplanation(stock) }
            }
            // SA-08: the fillings that count as jars of unknown size; a tap opens the filling, where the size is entered.
            if (state.unsizedFillings.isNotEmpty()) {
                item { Text(stringResource(R.string.batch_unsized_fillings), style = MaterialTheme.typography.titleSmall) }
                items(state.unsizedFillings, key = { it.meta.id }) { filling ->
                    Column(Modifier.clickable { onOpenFilling(filling.meta.id) }) {
                        ListItem(headlineContent = { Text(dates.format(filling.date) + " · " + pluralStringResource(R.plurals.sales_jars_count, filling.jars, filling.jars)) })
                        HorizontalDivider()
                    }
                }
            }
            item { OutlinedButton(onClick = onOpenHarvestBatch, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.batch_open_harvest)) } }
            item { Button(onClick = { onCorrection(null) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.batch_add_correction)) } }
            item { HorizontalDivider() }
            item { Text(stringResource(R.string.batch_sales), style = MaterialTheme.typography.titleMedium) }
            if (state.sales.isEmpty()) item { EmptyMessage(stringResource(R.string.batch_no_sales)) }
            items(state.sales, key = { it.saleId.toString() + it.date + it.jars + it.grams }) { row ->
                Column(Modifier.clickable { onOpenSale(row.saleId) }) {
                    ListItem(
                        headlineContent = {
                            Text(row.customerName ?: stringResource(if (row.customerDeleted) R.string.sales_customer_deleted else R.string.sales_no_customer))
                        },
                        supportingContent = {
                            Text(dates.format(row.date) + " · " + (row.productName ?: stringResource(R.string.sale_product_deleted)) + " · " + quantityText(row.jars, row.grams))
                        },
                    )
                    HorizontalDivider()
                }
            }
            item { Text(stringResource(R.string.batch_corrections), style = MaterialTheme.typography.titleMedium) }
            if (state.corrections.isEmpty()) item { EmptyMessage(stringResource(R.string.batch_no_corrections)) }
            items(state.corrections, key = { it.meta.id }) { correction ->
                Column(Modifier.clickable { onCorrection(correction.meta.id) }) {
                    ListItem(
                        headlineContent = { Text(stringResource(correction.reason.labelRes())) },
                        supportingContent = {
                            val amount = correction.jars?.let { n -> stringResource(R.string.correction_jars_of_size, n, correction.jarGrams ?: 0) }
                                ?: stringResource(R.string.sales_kilograms_value, correctionKilos(correction.grams ?: 0))
                            Text(dates.format(correction.date) + " · " + amount)
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

private fun correctionKilos(grams: Int): String =
    (if (grams < 0) "-" else "") + de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli(kotlin.math.abs(grams))

internal fun HoneyCorrectionReason.labelRes(): Int = when (this) {
    HoneyCorrectionReason.BREAKAGE -> R.string.correction_reason_breakage
    HoneyCorrectionReason.OWN_USE -> R.string.correction_reason_own_use
    HoneyCorrectionReason.GIFT -> R.string.correction_reason_gift
    HoneyCorrectionReason.LOSS -> R.string.correction_reason_loss
    HoneyCorrectionReason.INVENTORY -> R.string.correction_reason_inventory
}


/** SA-08: says what a negative stock means; nothing when no value is negative. */
@Composable
internal fun StockExplanation(stock: de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock) {
    if (stock.looseMissing) Text(stringResource(R.string.honey_stock_loose_missing), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    stock.sizesMissing.forEach { size ->
        Text(stringResource(R.string.honey_stock_jars_missing, size), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}
