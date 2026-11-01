package de.oswaldpitscheider.hivedirector.feature.harvest

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchDetailScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchListScreen
import java.util.UUID

data object BatchListRoute : NavKey

data class BatchDetailRoute(val id: UUID) : NavKey

/** Batch edit; a null [id] creates a new batch. */
data class BatchEditRoute(val id: UUID?) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.harvestEntries(navigate: (NavKey) -> Unit, back: () -> Unit) {
    entry<BatchListRoute> {
        BatchListScreen(onAdd = { navigate(BatchEditRoute(null)) }, onOpen = { navigate(BatchDetailRoute(it)) }, onBack = back)
    }
    entry<BatchDetailRoute> { route ->
        BatchDetailScreen(id = route.id, onEdit = { navigate(BatchEditRoute(route.id)) }, onClose = back)
    }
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
