package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.oswaldpitscheider.hivedirector.core.ui.component.AppTopBar
import de.oswaldpitscheider.hivedirector.core.ui.component.rememberDateFormatter
import de.oswaldpitscheider.hivedirector.core.ui.layout.ReadableScaffold
import de.oswaldpitscheider.hivedirector.core.ui.state.EmptyMessage
import de.oswaldpitscheider.hivedirector.core.ui.state.LoadingIndicator
import java.util.UUID

/** SA-11: the sales to a customer with product and batch. */
@Composable
internal fun CustomerSalesScreen(
    customerId: UUID,
    onBack: () -> Unit,
    onOpenSale: (UUID) -> Unit,
    viewModel: CustomerSalesViewModel = hiltViewModel<CustomerSalesViewModel, CustomerSalesViewModel.Factory>(
        key = "customer-sales/$customerId",
        creationCallback = { it.create(customerId) },
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dates = rememberDateFormatter()
    ReadableScaffold(topBar = { AppTopBar(stringResource(R.string.customer_sales_title, state.customerName.orEmpty()), onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingIndicator(Modifier.padding(padding))
            return@ReadableScaffold
        }
        LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.sales.isEmpty()) item { EmptyMessage(stringResource(R.string.customer_sales_empty)) }
            items(state.sales) { row ->
                Column(Modifier.clickable { onOpenSale(row.saleId) }) {
                    ListItem(
                        headlineContent = { Text(row.productName ?: stringResource(R.string.sale_product_deleted)) },
                        supportingContent = {
                            Text(
                                dates.format(row.date) + " · " + quantityText(row.jars, row.grams) + " · " +
                                    (row.batchCode?.let { stringResource(R.string.customer_sales_batch, it) } ?: stringResource(R.string.sale_batch_deleted)),
                            )
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
