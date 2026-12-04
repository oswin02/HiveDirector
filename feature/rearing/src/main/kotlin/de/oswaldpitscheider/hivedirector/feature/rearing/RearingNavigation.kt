package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** RS-03: the list of the rearing series. */
data object RearingListRoute : NavKey

/** RS-04: the page of a series. */
data class RearingSeriesRoute(val id: UUID) : NavKey

/** RS-01, RS-05: the form of a series; a null [id] adds one. */
data class RearingEditRoute(val id: UUID?) : NavKey

/** RS-14: adds mating nucs to a series. */
data class RearingNucsAddRoute(val seriesId: UUID) : NavKey

/** RS-14: a mating nuc of a series. */
data class RearingNucRoute(val seriesId: UUID, val cellId: UUID) : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [openColony], [openQueen], [openTask] and
 * [openHive] open screens of other features.
 */
fun EntryProviderScope<NavKey>.rearingEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    openColony: (UUID) -> Unit,
    openQueen: (UUID) -> Unit,
    openTask: (UUID) -> Unit,
    openHive: (UUID) -> Unit,
) {
    entry<RearingListRoute> {
        RearingListScreen(onBack = back, onAdd = { navigate(RearingEditRoute(null)) }, onOpen = { navigate(RearingSeriesRoute(it)) })
    }
    entry<RearingSeriesRoute> { route ->
        RearingSeriesScreen(
            id = route.id,
            onClose = back,
            onEdit = { navigate(RearingEditRoute(route.id)) },
            onOpenColony = openColony,
            onOpenQueen = openQueen,
            onOpenTask = openTask,
            onAddNucs = { navigate(RearingNucsAddRoute(route.id)) },
            onOpenNuc = { navigate(RearingNucRoute(route.id, it)) },
            onOpenHive = openHive,
        )
    }
    entry<RearingNucsAddRoute> { route -> RearingNucsAddScreen(route.seriesId, onClose = back) }
    entry<RearingNucRoute> { route -> RearingNucEditScreen(route.seriesId, route.cellId, onClose = back) }
    entry<RearingEditRoute> { route -> RearingEditScreen(id = route.id, onClose = back) }
}
