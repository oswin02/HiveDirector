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

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.salesEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    /** BU-13: the sync screen, where the business folder is connected. */
    openSync: () -> Unit,
) {
    entry<SalesRoute> {
        SalesScreen(
            onBack = back,
            onAdd = { navigate(SaleEditRoute(null)) },
            onOpen = { navigate(SaleEditRoute(it)) },
            onProducts = { navigate(ProductsRoute) },
            onCustomers = { navigate(CustomersRoute) },
            onOpenSync = openSync,
        )
    }
    entry<SaleEditRoute> { route -> SaleEditScreen(id = route.id, onClose = back) }
    entry<ProductsRoute> { ProductsScreen(onBack = back) }
    entry<CustomersRoute> { CustomersScreen(onBack = back) }
}
