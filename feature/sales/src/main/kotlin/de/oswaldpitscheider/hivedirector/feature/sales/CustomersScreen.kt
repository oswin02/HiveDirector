package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.ui.component.AddAction
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FactItem
import de.oswaldpitscheider.hivedirector.core.ui.component.FormActions
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** SA-02: the customers by name, searched by name, phone and address; a tap opens the customer (LF-23). */
@Composable
internal fun CustomersScreen(onBack: () -> Unit, onAdd: () -> Unit, onOpen: (UUID) -> Unit, viewModel: CustomersViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(
        topBar = { AppTopBar(stringResource(R.string.customers_title), onBack = onBack) { AddAction(stringResource(R.string.customers_add), onClick = onAdd) } },
    ) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(vertical = 8.dp)) {
            if (state.any) item { SearchField(state.query, viewModel::search, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
            when {
                !state.any -> item { EmptyMessage(stringResource(R.string.customers_empty), Modifier.padding(16.dp)) }
                state.rows.isEmpty() -> item { EmptyMessage(stringResource(R.string.customers_no_match), Modifier.padding(16.dp)) }
            }
            items(state.rows, key = { it.id }) { row ->
                Column(Modifier.clickable { onOpen(row.id) }) {
                    ListItem(
                        headlineContent = { Text(row.name) },
                        supportingContent = {
                            val parts = listOfNotNull(
                                stringResource(R.string.customers_retailer_marker).takeIf { row.retailer },
                                row.phone,
                                row.address,
                                stringResource(R.string.customers_inactive).takeIf { !row.active },
                            )
                            if (parts.isNotEmpty()) Text(parts.joinToString(" · "))
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/** SA-02, LF-14: a customer on a screen of its own; a saved one links to its sales (SA-11) and can be deleted. */
@Composable
internal fun CustomerEditScreen(
    id: UUID?,
    onClose: () -> Unit,
    onSales: (UUID) -> Unit,
    viewModel: CustomerEditViewModel = hiltViewModel<CustomerEditViewModel, CustomerEditViewModel.Factory>(
        key = "customer-edit/$id",
        creationCallback = { it.create(id) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.closed) { if (state.closed) onClose() }
    ReadableScaffold(topBar = { AppTopBar(stringResource(if (state.isNew) R.string.customers_new else R.string.customers_edit), onBack = onClose) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        val form = state.form
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (id != null) {
                FactItem(stringResource(R.string.customers_sales), form.name, onClick = { onSales(id) }, icon = UiR.drawable.ic_person)
            }
            FormTextField(
                label = stringResource(R.string.customers_name),
                value = form.name,
                onValueChange = { viewModel.update(form.copy(name = it)) },
                error = state.errors[CustomerField.NAME]?.let { stringResource(it.customerMessage()) },
                maxLength = Customer.NAME_MAX_LENGTH,
            )
            SwitchRow(stringResource(R.string.customers_retailer), form.retailer, { viewModel.update(form.copy(retailer = it)) })
            FormTextField(
                label = stringResource(R.string.customers_phone),
                value = form.phone,
                onValueChange = { viewModel.update(form.copy(phone = it)) },
                error = state.errors[CustomerField.PHONE]?.let { stringResource(it.customerMessage()) },
            )
            FormTextField(
                label = stringResource(R.string.customers_address),
                value = form.address,
                onValueChange = { viewModel.update(form.copy(address = it)) },
                error = state.errors[CustomerField.ADDRESS]?.let { stringResource(it.customerMessage()) },
                maxLength = Customer.ADDRESS_MAX_LENGTH,
            )
            FormTextField(stringResource(R.string.customers_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            if (!state.isNew) SwitchRow(stringResource(R.string.customers_active), form.active, { viewModel.update(form.copy(active = it)) })
            FormActions(onSave = viewModel::save, onDelete = if (state.isNew) null else viewModel::requestDelete)
        }
    }
    if (state.confirmingDelete) {
        ConfirmDeleteDialog(text = stringResource(R.string.customers_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}
