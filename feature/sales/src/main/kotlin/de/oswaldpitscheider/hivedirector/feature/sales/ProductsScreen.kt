package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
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
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** SA-01: the products honey is sold as, with their two prices; a tap opens the product (LF-23). */
@Composable
internal fun ProductsScreen(onBack: () -> Unit, onAdd: () -> Unit, onOpen: (UUID) -> Unit, viewModel: ProductsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(R.string.products_title), onBack = onBack) { AddAction(stringResource(R.string.products_add), onClick = onAdd) } },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(vertical = 8.dp)) {
            if (state.items.isEmpty()) item { EmptyMessage(stringResource(R.string.products_empty), Modifier.padding(16.dp)) }
            items(state.items, key = { it.id }) { row ->
                Column(Modifier.clickable { onOpen(row.id) }) {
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
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** SA-01, LF-14: a product on a screen of its own, with Save and, for a saved one, Delete. */
@Composable
internal fun ProductEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    viewModel: ProductEditViewModel = hiltViewModel<ProductEditViewModel, ProductEditViewModel.Factory>(
        key = "product-edit/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.products_new else R.string.products_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        fun message(field: ProductField) = state.errors[field]?.productMessage(field)
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FormTextField(
                label = stringResource(R.string.products_name),
                value = form.name,
                onValueChange = { viewModel.update(form.copy(name = it)) },
                error = message(ProductField.NAME)?.let { stringResource(it) },
                maxLength = Product.NAME_MAX_LENGTH,
            )
            FormTextField(stringResource(R.string.products_honey_type), form.honeyType, { viewModel.update(form.copy(honeyType = it)) })
            FormTextField(
                label = stringResource(R.string.products_jar_size),
                value = form.jarGrams,
                onValueChange = { viewModel.update(form.copy(jarGrams = it)) },
                error = message(ProductField.JAR_SIZE)?.let { stringResource(it) },
                wholeNumber = true,
            )
            FormTextField(
                label = stringResource(R.string.products_consumer_price),
                value = form.consumerPrice,
                onValueChange = { viewModel.update(form.copy(consumerPrice = it)) },
                error = message(ProductField.CONSUMER_PRICE)?.let { stringResource(it) },
                keyboardType = KeyboardType.Decimal,
            )
            FormTextField(
                label = stringResource(R.string.products_retailer_price),
                value = form.retailerPrice,
                onValueChange = { viewModel.update(form.copy(retailerPrice = it)) },
                error = message(ProductField.RETAILER_PRICE)?.let { stringResource(it) },
                keyboardType = KeyboardType.Decimal,
            )
            if (!state.isNew) SwitchRow(stringResource(R.string.products_active), form.active, { viewModel.update(form.copy(active = it)) })
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.products_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}
