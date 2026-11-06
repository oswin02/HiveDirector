package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** Labels for [hiveIds] (QR-10); null prints labels in advance for new hives (QR-19). */
data class LabelExportRoute(val hiveIds: List<UUID>?) : NavKey

/** QR-43, QR-44: labels for the containers [containerIds]; null prints labels of containers in advance. */
data class ContainerLabelsRoute(val containerIds: List<UUID>?) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.labelsEntries(back: () -> Unit) {
    entry<LabelExportRoute> { route -> LabelExportScreen(hiveIds = route.hiveIds, onClose = back) }
    entry<ContainerLabelsRoute> { route -> ContainerLabelsScreen(containerIds = route.containerIds, onClose = back) }
}
