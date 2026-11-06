package de.oswaldpitscheider.hivedirector.feature.harvest

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchDetailScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchListScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.ExtractionEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.OpenRemovalsScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.RemovalEditScreen
import java.util.UUID

data object BatchListRoute : NavKey

data class BatchDetailRoute(val id: UUID) : NavKey

/** Batch edit; a null [id] creates a new batch. */
data class BatchEditRoute(val id: UUID?) : NavKey

/** HV-13, HV-19: honey removal of [colonyId]; a null [id] records a new one. */
data class RemovalEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** HV-22: records an extraction in the batch [batchId], or changes the one with [id]. */
data class ExtractionEditRoute(val batchId: UUID, val id: UUID?) : NavKey

/** HV-21: the removals that are in no extraction. */
data object OpenRemovalsRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.harvestEntries(navigate: (NavKey) -> Unit, back: () -> Unit, scanRemovals: () -> Unit) {
    entry<BatchListRoute> {
        BatchListScreen(
            onAdd = { navigate(BatchEditRoute(null)) },
            onOpen = { navigate(BatchDetailRoute(it)) },
            onNotExtracted = { navigate(OpenRemovalsRoute) },
            onScanRemovals = scanRemovals,
            onBack = back,
        )
    }
    entry<BatchDetailRoute> { route ->
        BatchDetailScreen(
            id = route.id,
            onEdit = { navigate(BatchEditRoute(route.id)) },
            onRecordExtraction = { navigate(ExtractionEditRoute(route.id, null)) },
            onOpenExtraction = { navigate(ExtractionEditRoute(route.id, it)) },
            onClose = back,
        )
    }
    entry<ExtractionEditRoute> { route -> ExtractionEditScreen(route.batchId, route.id, onClose = back) }
    entry<OpenRemovalsRoute> { OpenRemovalsScreen(onOpen = { colonyId, id -> navigate(RemovalEditRoute(colonyId, id)) }, onBack = back) }
    entry<RemovalEditRoute> { route -> RemovalEditScreen(route.colonyId, route.id, onClose = back) }
    entry<BatchEditRoute> { route ->
        BatchEditScreen(
            id = route.id,
            // A new batch opens its detail in place of the form, so back returns to the list.
            onCreated = { created ->
                back()
                navigate(BatchDetailRoute(created))
            },
            onClose = back,
        )
    }
}
