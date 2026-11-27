package de.oswaldpitscheider.hivedirector.feature.inspections

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.inspections.combs.CombChangeEditScreen
import de.oswaldpitscheider.hivedirector.feature.inspections.edit.InspectionEditScreen
import de.oswaldpitscheider.hivedirector.feature.inspections.feeding.FeedingEditScreen
import de.oswaldpitscheider.hivedirector.feature.inspections.feeding.FeedingsScreen
import java.util.UUID

/** Inspection edit of a colony; a null [id] records a new inspection. */
data class InspectionEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** CB-01, CB-05: combs and boxes of a colony; a null [id] records a new record. */
data class CombChangeEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** FD-03, FD-07: a feeding of a colony; a null [id] records a new feeding. */
data class FeedingEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** FD-11: the feedings of a colony. */
data class FeedingsRoute(val colonyId: UUID) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [takePhoto] opens the camera in the app
 * for [remaining] more photos (PH-01), [openSync] the sync screen (AT-07).
 */
fun EntryProviderScope<NavKey>.inspectionsEntries(back: () -> Unit, takePhoto: (remaining: Int) -> Unit, openSync: () -> Unit, openFeeding: (colonyId: UUID, id: UUID) -> Unit) {
    entry<InspectionEditRoute> { route ->
        InspectionEditScreen(colonyId = route.colonyId, id = route.id, onClose = back, onTakePhoto = takePhoto, onOpenSync = openSync)
    }
    entry<CombChangeEditRoute> { route ->
        CombChangeEditScreen(colonyId = route.colonyId, id = route.id, onClose = back)
    }
    entry<FeedingEditRoute> { route ->
        FeedingEditScreen(colonyId = route.colonyId, id = route.id, onClose = back)
    }
    entry<FeedingsRoute> { route ->
        FeedingsScreen(colonyId = route.colonyId, onOpen = { openFeeding(route.colonyId, it) }, onClose = back)
    }
}
