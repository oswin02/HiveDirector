package de.oswaldpitscheider.hivedirector.feature.money

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** The bookings of a month (MO-06), reached from the Business area. */
data object MoneyRoute : NavKey

/** A booking; a null [id] records a new one (MO-01). */
data class BookingEditRoute(val id: UUID?) : NavKey

/** The own subcategories (MO-03). */
data object SubcategoriesRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.moneyEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    /** MO-07: opens a sale from the list, from the sales feature. */
    openSale: (UUID) -> Unit,
    /** BU-13, AT-07: the sync screen, where the business folder is connected. */
    openSync: () -> Unit,
    /** MO-05: the camera in the app for [remaining] more receipts. */
    takePhoto: (remaining: Int) -> Unit,
) {
    entry<MoneyRoute> {
        MoneyScreen(
            onBack = back,
            onAdd = { navigate(BookingEditRoute(null)) },
            onOpen = { navigate(BookingEditRoute(it)) },
            onOpenSale = openSale,
            onSubcategories = { navigate(SubcategoriesRoute) },
            onOpenSync = openSync,
        )
    }
    entry<BookingEditRoute> { route -> BookingEditScreen(id = route.id, onClose = back, onTakePhoto = takePhoto, onOpenSync = openSync) }
    entry<SubcategoriesRoute> { SubcategoriesScreen(onBack = back) }
}
