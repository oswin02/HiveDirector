package de.oswaldpitscheider.hivedirector.feature.inspections

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.inspections.edit.InspectionEditScreen
import de.oswaldpitscheider.hivedirector.feature.inspections.round.RoundScreen
import java.util.UUID

/** Inspection edit of a colony; a null [id] records a new inspection. */
data class InspectionEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** WA-05: a round through the colonies of an apiary. */
data class RoundRoute(val apiaryId: UUID) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [scan] opens the scanner, which
 * belongs to another feature (WA-06).
 */
fun EntryProviderScope<NavKey>.inspectionsEntries(navigate: (NavKey) -> Unit, back: () -> Unit, scan: () -> Unit) {
    entry<InspectionEditRoute> { route -> InspectionEditScreen(colonyId = route.colonyId, id = route.id, onClose = back) }
    entry<RoundRoute> { route ->
        RoundScreen(
            apiaryId = route.apiaryId,
            onScan = scan,
            onInspect = { navigate(InspectionEditRoute(it, null)) },
            onClose = back,
        )
    }
}
