package de.oswaldpitscheider.hivedirector.feature.register

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterPurchaseRow
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterTreatmentRow
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** The treatment register (TR-04 to TR-06): one year, both lists, the export. */
@Composable
internal fun RegisterScreen(
    onBack: () -> Unit,
    onAddPurchase: () -> Unit,
    onOpenPurchase: (UUID) -> Unit,
    onOpenTreatment: (Treatment) -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // TR-05: the finished PDF goes to the share sheet, once; a failure says so.
    LaunchedEffect(state.exported) {
        state.exported?.let { path ->
            sharePdf(context, File(path))
            viewModel.exportShown()
        }
    }
    LaunchedEffect(state.exportFailed) {
        if (state.exportFailed) {
            Toast.makeText(context, R.string.register_export_failed, Toast.LENGTH_LONG).show()
            viewModel.exportShown()
        }
    }
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.register_title), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
        } else {
            Box(Modifier.padding(padding)) {
                RegisterContent(
                    state = state, exporting = state.exporting,
                    onYear = viewModel::selectYear, onAddPurchase = onAddPurchase, onOpenPurchase = onOpenPurchase,
                    onOpenTreatment = onOpenTreatment, onExport = viewModel::export,
                )
            }
        }
    }
}

@Composable
internal fun RegisterContent(
    state: RegisterState,
    exporting: Boolean,
    onYear: (Int) -> Unit,
    onAddPurchase: () -> Unit,
    onOpenPurchase: (UUID) -> Unit,
    onOpenTreatment: (Treatment) -> Unit,
    onExport: () -> Unit,
) {
    val dates = rememberDateFormatter()
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // TR-06: the register is the beekeeper's own record.
        Text(stringResource(R.string.register_own_record), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.years.forEach { year -> FilterChip(selected = year == state.year, onClick = { onYear(year) }, label = { Text("$year") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAddPurchase) { Text(stringResource(R.string.register_add_purchase)) }
            OutlinedButton(onClick = onExport, enabled = !exporting) { Text(stringResource(R.string.register_export)) }
        }
        if (state.data.treatments.isEmpty() && state.data.purchases.isEmpty()) {
            Text(stringResource(R.string.register_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.data.treatments.isNotEmpty()) {
            Text(stringResource(R.string.register_treatments), style = MaterialTheme.typography.titleMedium)
            state.data.treatments.forEach { row ->
                ListItem(
                    overlineContent = { Text(dates.format(row.treatment.date)) },
                    headlineContent = { Text(treatmentTitle(row)) },
                    supportingContent = treatmentDetails(row).takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                    modifier = Modifier.clickable { onOpenTreatment(row.treatment) },
                )
                HorizontalDivider()
            }
        }
        if (state.data.purchases.isNotEmpty()) {
            Text(stringResource(R.string.register_purchases), style = MaterialTheme.typography.titleMedium)
            state.data.purchases.forEach { row ->
                ListItem(
                    overlineContent = { Text(dates.format(row.purchase.purchasedOn)) },
                    headlineContent = { Text(row.purchase.product) },
                    supportingContent = purchaseDetails(row).takeIf { it.isNotEmpty() }?.let { { Text(it) } },
                    modifier = Modifier.clickable { onOpenPurchase(row.purchase.meta.id) },
                )
                HorizontalDivider()
            }
        }
    }
}

/** E.g. "Linde · Oxalsäure". */
@Composable
private fun treatmentTitle(row: RegisterTreatmentRow): String =
    listOf(row.colonyName ?: stringResource(R.string.register_colony), row.treatment.product).joinToString(" · ")

/** E.g. "50 ml · Withdrawal 0 days · Batch B-17 · Huber · Hans". */
@Composable
private fun treatmentDetails(row: RegisterTreatmentRow): String = listOfNotNull(
    row.treatment.dose,
    pluralStringResource(R.plurals.register_withdrawal_days, row.treatment.withdrawalDays, row.treatment.withdrawalDays),
    row.purchase?.batchNumber?.let { stringResource(R.string.register_batch, it) },
    row.purchase?.supplier,
    row.personName,
).joinToString(" · ")

/** E.g. "Batch B-17 · Huber · 2 × 1 l · 2 receipts". */
@Composable
private fun purchaseDetails(row: RegisterPurchaseRow): String = listOfNotNull(
    row.purchase.batchNumber?.let { stringResource(R.string.register_batch, it) },
    row.purchase.supplier,
    row.purchase.quantity,
    row.receipts.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.register_receipt_count, it, it) },
).joinToString(" · ")

/** TR-05: hands the PDF from the cache to the share sheet through the provider of this module. */
private fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.register", file)
    val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, null))
}
