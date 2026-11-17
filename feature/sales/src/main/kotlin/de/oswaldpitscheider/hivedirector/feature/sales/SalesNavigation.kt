package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** The sales of a month (SA-07), reached from the Business area. */
data object SalesRoute : NavKey

/** A sale; a null [id] records a new one (SA-03). */
data class SaleEditRoute(val id: UUID?) : NavKey

/** The products honey is sold as (SA-01). */
data object ProductsRoute : NavKey

/** The customers (SA-02). */
data object CustomersRoute : NavKey

/** SA-09: the honey stock. */
data object HoneyStockRoute : NavKey

/** SA-11: a batch with its stock, sales and corrections. */
data class BatchSalesRoute(val batchId: UUID) : NavKey

/** SA-10: a correction of the stock of a batch; a null [id] records a new one. */
data class HoneyCorrectionRoute(val batchId: UUID, val id: UUID?) : NavKey

/** SA-11: the sales to a customer. */
data class CustomerSalesRoute(val customerId: UUID) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.salesEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    /** BU-13: the sync screen, where the business folder is connected. */
    openSync: () -> Unit,
    /** SA-11: the batch in the honey harvest. */
    openHarvestBatch: (UUID) -> Unit,
    /** SA-08: a filling of a batch, by batch and filling. */
    openFilling: (UUID, UUID) -> Unit,
) {
    entry<SalesRoute> {
        SalesScreen(
            onBack = back,
            onAdd = { navigate(SaleEditRoute(null)) },
            onOpen = { navigate(SaleEditRoute(it)) },
            onProducts = { navigate(ProductsRoute) },
            onCustomers = { navigate(CustomersRoute) },
            onStock = { navigate(HoneyStockRoute) },
            onOpenSync = openSync,
        )
    }
    entry<SaleEditRoute> { route -> SaleEditScreen(id = route.id, onClose = back) }
    entry<ProductsRoute> { ProductsScreen(onBack = back) }
    entry<CustomersRoute> { CustomersScreen(onBack = back, onSales = { navigate(CustomerSalesRoute(it)) }) }
    entry<HoneyStockRoute> { HoneyStockScreen(onBack = back, onOpenBatch = { navigate(BatchSalesRoute(it)) }) }
    entry<BatchSalesRoute> { route ->
        BatchSalesScreen(
            batchId = route.batchId,
            onBack = back,
            onCorrection = { navigate(HoneyCorrectionRoute(route.batchId, it)) },
            onOpenSale = { navigate(SaleEditRoute(it)) },
            onOpenHarvestBatch = { openHarvestBatch(route.batchId) },
            onOpenFilling = { openFilling(route.batchId, it) },
        )
    }
    entry<HoneyCorrectionRoute> { route -> HoneyCorrectionEditScreen(batchId = route.batchId, id = route.id, onClose = back) }
    entry<CustomerSalesRoute> { route -> CustomerSalesScreen(customerId = route.customerId, onBack = back, onOpenSale = { navigate(SaleEditRoute(it)) }) }
}
