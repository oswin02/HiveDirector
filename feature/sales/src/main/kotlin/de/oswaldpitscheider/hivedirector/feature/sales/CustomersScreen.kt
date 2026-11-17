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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.ConfirmDeleteDialog
import de.oswaldpitscheider.hivedirector.core.ui.component.FormTextField
import de.oswaldpitscheider.hivedirector.core.ui.component.SearchField
import de.oswaldpitscheider.hivedirector.core.ui.component.SwitchRow
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator

/** SA-02: the customers by name, searched by name, phone and address. */
@Composable
internal fun CustomersScreen(onBack: () -> Unit, onSales: (java.util.UUID) -> Unit, viewModel: CustomersViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.customers_title), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Button(onClick = viewModel::startAdding, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.customers_add)) } }
            if (state.any) item { SearchField(state.query, viewModel::search, Modifier.fillMaxWidth()) }
            when {
                !state.any -> item { EmptyMessage(stringResource(R.string.customers_empty)) }
                state.rows.isEmpty() -> item { EmptyMessage(stringResource(R.string.customers_no_match)) }
            }
            items(state.rows, key = { it.id }) { row ->
                Column {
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
                        trailingContent = {
                            Column {
                                TextButton(onClick = { onSales(row.id) }) { Text(stringResource(R.string.customers_sales)) }
                                TextButton(onClick = { viewModel.startEditing(row.id) }) { Text(stringResource(UiR.string.core_ui_edit)) }
                                TextButton(onClick = { viewModel.setActive(row.id, !row.active) }) {
                                    Text(stringResource(if (row.active) R.string.customers_make_inactive else R.string.customers_make_active))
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
    state.editing?.let { CustomerDialogContent(it, viewModel) }
    state.confirmingDelete?.let {
        ConfirmDeleteDialog(text = stringResource(R.string.customers_delete), onConfirm = viewModel::confirmDelete, onDismiss = viewModel::dismissDelete)
    }
}

@Composable
private fun CustomerDialogContent(dialog: CustomerDialog, viewModel: CustomersViewModel) {
    val form = dialog.form
    AlertDialog(
        onDismissRequest = viewModel::cancel,
        title = { Text(stringResource(if (dialog.id == null) R.string.customers_new else R.string.customers_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormTextField(
                    label = stringResource(R.string.customers_name),
                    value = form.name,
                    onValueChange = { viewModel.update(form.copy(name = it)) },
                    error = dialog.errors[CustomerField.NAME]?.let { stringResource(it.customerMessage()) },
                    maxLength = Customer.NAME_MAX_LENGTH,
                )
                SwitchRow(stringResource(R.string.customers_retailer), form.retailer, { viewModel.update(form.copy(retailer = it)) })
                FormTextField(
                    label = stringResource(R.string.customers_phone),
                    value = form.phone,
                    onValueChange = { viewModel.update(form.copy(phone = it)) },
                    error = dialog.errors[CustomerField.PHONE]?.let { stringResource(it.customerMessage()) },
                )
                FormTextField(
                    label = stringResource(R.string.customers_address),
                    value = form.address,
                    onValueChange = { viewModel.update(form.copy(address = it)) },
                    error = dialog.errors[CustomerField.ADDRESS]?.let { stringResource(it.customerMessage()) },
                    maxLength = Customer.ADDRESS_MAX_LENGTH,
                )
                FormTextField(stringResource(R.string.customers_notes), form.notes, { viewModel.update(form.copy(notes = it)) }, singleLine = false)
            }
        },
        confirmButton = { TextButton(onClick = viewModel::save) { Text(stringResource(UiR.string.core_ui_save)) } },
        dismissButton = { TextButton(onClick = viewModel::cancel) { Text(stringResource(UiR.string.core_ui_cancel)) } },
    )
}
