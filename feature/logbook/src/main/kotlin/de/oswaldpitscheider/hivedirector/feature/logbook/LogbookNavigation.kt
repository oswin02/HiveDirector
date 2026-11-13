package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** The trips of a year (VL-06), reached from the Business area. */
data object LogbookRoute : NavKey

/** The vehicles (VL-01). */
data object VehiclesRoute : NavKey

/** A trip; a null [id] records a new one (VL-02). */
data class TripEditRoute(val id: UUID?) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.logbookEntries(navigate: (NavKey) -> Unit, back: () -> Unit) {
    entry<LogbookRoute> {
        LogbookScreen(onBack = back, onAdd = { navigate(TripEditRoute(null)) }, onOpen = { navigate(TripEditRoute(it)) }, onVehicles = { navigate(VehiclesRoute) })
    }
    entry<VehiclesRoute> { VehiclesScreen(onBack = back) }
    entry<TripEditRoute> { route -> TripEditScreen(id = route.id, onClose = back) }
}
