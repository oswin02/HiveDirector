package de.oswaldpitscheider.hivedirector.feature.register

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.util.UUID

/** The treatment register (TR-04). */
data object RegisterRoute : NavKey

/** A medicine purchase; a null [id] records a new one (TR-01). */
data class PurchaseEditRoute(val id: UUID?) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [openTreatment] opens the treatment form of
 * `:feature:reminders`, [takePhoto] the camera in the app for [remaining] more receipts (TR-02), [openSync] the sync screen (AT-07).
 */
fun EntryProviderScope<NavKey>.registerEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    openTreatment: (Treatment) -> Unit,
    takePhoto: (remaining: Int) -> Unit,
    openSync: () -> Unit,
) {
    entry<RegisterRoute> {
        RegisterScreen(
            onBack = back,
            onAddPurchase = { navigate(PurchaseEditRoute(null)) },
            onOpenPurchase = { navigate(PurchaseEditRoute(it)) },
            onOpenTreatment = openTreatment,
        )
    }
    entry<PurchaseEditRoute> { route -> PurchaseEditScreen(id = route.id, onClose = back, onTakePhoto = takePhoto, onOpenSync = openSync) }
}
