package de.oswaldpitscheider.hivedirector.feature.harvest

import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.AnalysisEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchDetailScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.BatchListScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.CleaningEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.CleaningListScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.ContainerScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.ContainerTypesScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.ContainersScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.ExtractionEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.FillingEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.LiquefactionEditScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.batch.OpenRemovalsScreen
import de.oswaldpitscheider.hivedirector.feature.harvest.colony.RemovalEditScreen
import java.util.UUID

data object BatchListRoute : NavKey

data class BatchDetailRoute(val id: UUID) : NavKey

/** Batch edit; a null [id] creates a new batch. */
data class BatchEditRoute(val id: UUID?, val containerId: UUID? = null) : NavKey

/** HV-13, HV-19: honey removal of [colonyId]; a null [id] records a new one. */
data class RemovalEditRoute(val colonyId: UUID, val id: UUID?) : NavKey

/** HV-22: records an extraction in the batch [batchId], or changes the one with [id]. */
data class ExtractionEditRoute(val batchId: UUID, val id: UUID?) : NavKey

/** HQ-03: records an analysis of the batch [batchId], or changes the one with [id]. */
data class AnalysisEditRoute(val batchId: UUID, val id: UUID?) : NavKey

/** HQ-07: records a filling of the batch [batchId], or changes the one with [id]. */
data class FillingEditRoute(val batchId: UUID, val id: UUID?) : NavKey

/** HQ-09: records a re-liquefying of the batch [batchId], or changes the one with [id]. */
data class LiquefactionEditRoute(val batchId: UUID, val id: UUID?) : NavKey

/** HQ-13: the cleanings of the extraction room. */
data object CleaningListRoute : NavKey

/** HQ-13: records a cleaning, or changes the one with [id]; [epochDay] is the day a cleaning is started for (HQ-15). */
data class CleaningEditRoute(val id: UUID?, val epochDay: Long? = null) : NavKey

/** HV-21: the removals that are in no extraction. */
data object OpenRemovalsRoute : NavKey

/** HV-26: the containers of the honey harvest. */
data object ContainersRoute : NavKey

/** HV-28: the container types. */
data object ContainerTypesRoute : NavKey

/** HV-31: one container with its batch and its tasks. */
data class ContainerRoute(val id: UUID) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.harvestEntries(
    navigate: (NavKey) -> Unit,
    back: () -> Unit,
    scanRemovals: () -> Unit,
    /** QR-43, QR-44: prints the labels of containers; null prints labels in advance. */
    printContainerLabels: (List<UUID>?) -> Unit,
    /** QR-45: scans a container for the batch form; the container comes back through `PickedContainer`. */
    scanContainer: () -> Unit,
    /** HV-31, HV-32: the open tasks of a container with "Add task", from the tasks feature. */
    containerTasks: @Composable (containerId: UUID) -> Unit,
    /** HQ-06: the camera in the app for [remaining] more lab reports. */
    takePhoto: (remaining: Int) -> Unit,
    /** AT-07: the sync screen. */
    openSync: () -> Unit,
    /** ST-06: the choice of the jar, lid and label item of a filling, from the stock feature; nothing while the business area is closed. */
    fillingItems: @Composable (items: FillingStockItems, onChange: (FillingStockItems) -> Unit, isNew: Boolean) -> Unit,
    /** SA-11: the row of a batch that opens its stock and sales, from the sales feature; nothing while the business area is closed. */
    batchBusinessLink: @Composable (batchId: UUID) -> Unit,
) {
    entry<BatchListRoute> {
        BatchListScreen(
            onAdd = { navigate(BatchEditRoute(null)) },
            onOpen = { navigate(BatchDetailRoute(it)) },
            onNotExtracted = { navigate(OpenRemovalsRoute) },
            onContainers = { navigate(ContainersRoute) },
            onCleanings = { navigate(CleaningListRoute) },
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
            onAddAnalysis = { navigate(AnalysisEditRoute(route.id, null)) },
            onOpenAnalysis = { navigate(AnalysisEditRoute(route.id, it)) },
            onAddFilling = { navigate(FillingEditRoute(route.id, null)) },
            onOpenFilling = { navigate(FillingEditRoute(route.id, it)) },
            onAddLiquefaction = { navigate(LiquefactionEditRoute(route.id, null)) },
            onOpenLiquefaction = { navigate(LiquefactionEditRoute(route.id, it)) },
            onAddCleaning = { navigate(CleaningEditRoute(null, it.toEpochDay())) },
            onOpenCleaning = { navigate(CleaningEditRoute(it)) },
            onClose = back,
            containerTasks = containerTasks,
            businessLink = batchBusinessLink,
        )
    }
    entry<ContainersRoute> {
        ContainersScreen(
            onPrintLabels = printContainerLabels,
            onContainerTypes = { navigate(ContainerTypesRoute) },
            onOpen = { navigate(ContainerRoute(it)) },
            onBack = back,
        )
    }
    entry<ContainerRoute> { route ->
        ContainerScreen(
            id = route.id,
            onOpenBatch = { navigate(BatchDetailRoute(it)) },
            onClose = back,
            tasks = { containerTasks(route.id) },
        )
    }
    entry<ContainerTypesRoute> { ContainerTypesScreen(onBack = back) }
    entry<ExtractionEditRoute> { route -> ExtractionEditScreen(route.batchId, route.id, onClose = back) }
    entry<CleaningListRoute> { CleaningListScreen(onAdd = { navigate(CleaningEditRoute(null)) }, onOpen = { navigate(CleaningEditRoute(it)) }, onBack = back) }
    entry<CleaningEditRoute> { route -> CleaningEditScreen(route.id, route.epochDay?.let(java.time.LocalDate::ofEpochDay), onClose = back) }
    entry<FillingEditRoute> { route -> FillingEditScreen(route.batchId, route.id, onClose = back, stockItems = fillingItems) }
    entry<LiquefactionEditRoute> { route -> LiquefactionEditScreen(route.batchId, route.id, onClose = back) }
    entry<AnalysisEditRoute> { route -> AnalysisEditScreen(route.batchId, route.id, onClose = back, onTakePhoto = takePhoto, onOpenSync = openSync) }
    entry<OpenRemovalsRoute> { OpenRemovalsScreen(onOpen = { colonyId, id -> navigate(RemovalEditRoute(colonyId, id)) }, onBack = back) }
    entry<RemovalEditRoute> { route -> RemovalEditScreen(route.colonyId, route.id, onClose = back) }
    entry<BatchEditRoute> { route ->
        BatchEditScreen(
            id = route.id,
            containerId = route.containerId,
            onScanContainer = scanContainer,
            // A new batch opens its detail in place of the form, so back returns to the list.
            onCreated = { created ->
                back()
                navigate(BatchDetailRoute(created))
            },
            onClose = back,
        )
    }
}
