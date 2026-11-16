package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** The stock list (ST-09), reached from the Business area; [onlyLow] opens it filtered to the items at or below their minimum (ST-10). */
data class StockRoute(val onlyLow: Boolean = false) : NavKey

/** An item with its stock and history (ST-11). */
data class StockItemRoute(val id: UUID) : NavKey

/** An item; a null [id] adds a new one (ST-01). */
data class StockItemEditRoute(val id: UUID?) : NavKey

/** A booking on [itemId]; a null [id] books anew (ST-05). */
data class StockBookingRoute(val itemId: UUID, val id: UUID?) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.stockEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    /** ST-11: opens the filling of a batch from the history of an item, from the harvest feature. */
    openFilling: (batchId: UUID, fillingId: UUID) -> Unit,
) {
    entry<StockRoute> { route -> StockScreen(onlyLow = route.onlyLow, onBack = back, onAdd = { navigate(StockItemEditRoute(null)) }, onOpen = { navigate(StockItemRoute(it)) }) }
    entry<StockItemRoute> { route ->
        StockItemScreen(
            id = route.id,
            onClose = back,
            onEdit = { navigate(StockItemEditRoute(route.id)) },
            onBook = { navigate(StockBookingRoute(route.id, null)) },
            onOpenBooking = { navigate(StockBookingRoute(route.id, it)) },
            onOpenFilling = openFilling,
        )
    }
    entry<StockItemEditRoute> { route -> StockItemEditScreen(id = route.id, onClose = back) }
    entry<StockBookingRoute> { route -> StockBookingScreen(itemId = route.itemId, id = route.id, onClose = back) }
}
