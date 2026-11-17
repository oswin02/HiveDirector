package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage

/** SA-01: the products honey is sold as, with their two prices. */
@Composable
internal fun ProductsScreen(onBack: () -> Unit, viewModel: ProductsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.products_title), onBack = onBack) }) { padding ->
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Button(onClick = viewModel::startAdding, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.products_add)) } }
            if (state.items.isEmpty()) item { EmptyMessage(stringResource(R.string.products_empty)) }
            items(state.items, key = { it.id }) { row ->
                Column {
                    ListItem(
                        headlineContent = { Text(row.name) },
                        supportingContent = {
                            val size = row.jarGrams?.let { stringResource(R.string.products_jar, it) } ?: stringResource(R.string.products_loose)
                            val prices = if (row.retailerPriceCents != null) {
                                stringResource(R.string.products_prices_retailer, formatEuro(row.consumerPriceCents.toLong()), formatEuro(row.retailerPriceCents.toLong()))
                            } else {
                                stringResource(R.string.products_prices, formatEuro(row.consumerPriceCents.toLong()))
                            }
                            Text(listOfNotNull(row.honeyType, size, prices, stringResource(R.string.products_inactive).takeIf { !row.active }).joinToString(" · "))
                        },
                        trailingContent = {
                            Column {
                                TextButton(onClick = { viewModel.startEditing(row.id) }) { Text(stringResource(UiR.string.core_ui_edit)) }
                                TextButton(onClick = { viewModel.setActive(row.id, !row.active) }) {
                                    Text(stringResource(if (row.active) R.string.products_make_inactive else R.string.products_make_active))
                                }
                                TextButton(onClick = { viewModel.requestDelete(row.id) }) { Text(stringResource(UiR.string.core_ui_delete)) }
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
    state.editing?.let { ProductDialogContent(it, viewModel) }
    state.confirmingDelete?.let {
        ConfirmDeleteDialog(text = stringResource(R.string.products_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

@Composable
private fun ProductDialogContent(dialog: ProductDialog, viewModel: ProductsViewModel) {
    val form = dialog.form
    fun message(field: ProductField) = dialog.errors[field]
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (dialog.id == null) R.string.products_new else R.string.products_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormTextField(
                    label = stringResource(R.string.products_name),
                    value = form.name,
                    onValueChange = { viewModel.update(form.copy(name = it)) },
                    error = message(ProductField.NAME)?.let { stringResource(it.productMessage(ProductField.NAME)) },
                    maxLength = Product.NAME_MAX_LENGTH,
                )
                FormTextField(stringResource(R.string.products_honey_type), form.honeyType, { viewModel.update(form.copy(honeyType = it)) })
                FormTextField(
                    label = stringResource(R.string.products_jar_size),
                    value = form.jarGrams,
                    onValueChange = { viewModel.update(form.copy(jarGrams = it)) },
                    error = message(ProductField.JAR_SIZE)?.let { stringResource(it.productMessage(ProductField.JAR_SIZE)) },
                    wholeNumber = true,
                )
                FormTextField(
                    label = stringResource(R.string.products_consumer_price),
                    value = form.consumerPrice,
                    onValueChange = { viewModel.update(form.copy(consumerPrice = it)) },
                    error = message(ProductField.CONSUMER_PRICE)?.let { stringResource(it.productMessage(ProductField.CONSUMER_PRICE)) },
                    keyboardType = KeyboardType.Decimal,
                )
                FormTextField(
                    label = stringResource(R.string.products_retailer_price),
                    value = form.retailerPrice,
                    onValueChange = { viewModel.update(form.copy(retailerPrice = it)) },
                    error = message(ProductField.RETAILER_PRICE)?.let { stringResource(it.productMessage(ProductField.RETAILER_PRICE)) },
                    keyboardType = KeyboardType.Decimal,
                )
            }
        },
        confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = { TextButton(onClick = viewModel::cancel) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
