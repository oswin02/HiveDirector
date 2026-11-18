package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.WarningText
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.DateField
import de.oswaldpitscheider.hivedirector.core.ui.component.PickerField
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** Records a sale with its lines, or edits one (SA-03, SA-04). */
@Composable
internal fun SaleEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: SaleEditViewModel = hiltViewModel<SaleEditViewModel, SaleEditViewModel.Factory>(
        key = "sale/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.sale_new else R.string.sale_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DateField(
                label = stringResource(R.string.sale_date),
                date = form.date,
                latest = state.today,
                error = state.errors[SaleField.DATE]?.let { stringResource(it.saleMessage()) },
                onPick = { viewModel.update(form.copy(date = it)) },
            )
            val none = stringResource(R.string.sale_customer_none)
            PickerField(
                label = stringResource(R.string.sale_customer),
                options = listOf<Pair<UUID?, String>>(null to none) + state.customers +
                    listOfNotNull(form.customerId?.takeIf { state.customerDeleted }?.let { it to stringResource(R.string.sales_customer_deleted) }),
                selected = form.customerId,
                onSelect = { viewModel.update(form.copy(customerId = it)) },
                error = state.errors[SaleField.CUSTOMER]?.let { stringResource(it.saleMessage()) },
            )
            form.lines.forEachIndexed { index, line -> LineFields(index, line, state, viewModel) }
            state.errors[SaleField.LINES]?.let { Text(stringResource(it.saleMessage()), color = MaterialTheme.colorScheme.error) }
            OutlinedButton(onClick = viewModel::addLine, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sale_add_line)) }
            Text(stringResource(R.string.sale_total, formatEuro(state.totalCents)), style = MaterialTheme.typography.titleMedium)
            FormTextField(
                label = stringResource(R.string.sale_notes),
                value = form.notes,
                onValueChange = { viewModel.update(form.copy(notes = it)) },
                singleLine = false,
            )
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.sale_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

/** One line: the product, the batch, the quantity in jars or kilograms, the price and the rate (SA-03). */
@Composable
private fun LineFields(index: Int, line: SaleLineForm, state: SaleEditState, viewModel: SaleEditViewModel) {
    val problems = state.lineErrors[index].orEmpty()
    val product = state.products.find { it.id == line.productId }
    val loose = product != null && product.jarGrams == null
    HorizontalDivider()
    // A line stays short, so that two fit on a screen: the remove symbol beside the title, the numbers in one row.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.sale_line, index + 1), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        if (state.form.lines.size > 1) {
            IconButton(onClick = { viewModel.removeLine(index) }) {
                Icon(painterResource(UiR.drawable.ic_delete), contentDescription = stringResource(R.string.sale_remove_line))
            }
        }
    }
    PickerField(
        label = stringResource(R.string.sale_product),
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.sale_pick)) + state.products.map { it.id to it.name } +
            listOfNotNull(line.productId?.takeIf { it in state.deletedProducts }?.let { it to stringResource(R.string.sale_product_deleted) }),
        selected = line.productId,
        onSelect = { id -> id?.let { viewModel.chooseProduct(index, it) } },
        error = problems[LineField.PRODUCT]?.let { stringResource(it.lineMessage()) },
    )
    PickerField(
        label = stringResource(R.string.sale_batch),
        options = listOf<Pair<UUID?, String>>(null to stringResource(R.string.sale_pick)) +
            (state.lineBatches.getOrNull(index) ?: state.batches).map { it.id to (it.code + (it.honeyType?.let { type -> " · $type" } ?: "")) } +
            listOfNotNull(line.batchId?.takeIf { it in state.deletedBatches }?.let { it to stringResource(R.string.sale_batch_deleted) }),
        selected = line.batchId,
        onSelect = { viewModel.update(state.form.copy(lines = state.form.lines.mapIndexed { i, l -> if (i == index) l.copy(batchId = it) else l })) },
        error = problems[LineField.BATCH]?.let { stringResource(it.lineMessage()) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormTextField(
            label = stringResource(if (loose) R.string.sale_kilograms else R.string.sale_jars),
            value = line.quantity,
            onValueChange = { viewModel.update(state.form.copy(lines = state.form.lines.mapIndexed { i, l -> if (i == index) l.copy(quantity = it) else l })) },
            modifier = Modifier.weight(1f),
            error = problems[LineField.QUANTITY]?.let { stringResource(it.lineMessage()) },
            keyboardType = KeyboardType.Decimal,
        )
        FormTextField(
            label = stringResource(if (loose) R.string.sale_price_kilo else R.string.sale_price_jar),
            value = line.price,
            onValueChange = { viewModel.setPrice(index, it) },
            modifier = Modifier.weight(1f),
            error = problems[LineField.PRICE]?.let { stringResource(it.priceMessage()) },
            keyboardType = KeyboardType.Decimal,
        )
        FormTextField(
            label = stringResource(R.string.sale_vat),
            value = line.vat,
            onValueChange = { viewModel.update(state.form.copy(lines = state.form.lines.mapIndexed { i, l -> if (i == index) l.copy(vat = it) else l })) },
            modifier = Modifier.weight(0.8f),
            error = problems[LineField.VAT]?.let { stringResource(it.lineMessage()) },
            keyboardType = KeyboardType.Decimal,
        )
    }
    // SA-05, LF-24: more than the batch has on stock; saving stays possible.
    state.stockWarnings[index]?.let { onStock -> WarningText(stringResource(R.string.sale_stock_warning, amountText(onStock, loose))) }
}
