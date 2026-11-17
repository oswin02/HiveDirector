package de.oswaldpitscheider.hivedirector.feature.evaluations

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** The key figures of a year (EV-01), reached from the Business area. */
data object EvaluationsRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.evaluationsEntries(
    back: () -> Unit,
    /** BU-13, EV-11: the sync screen, where the business folder is connected. */
    openSync: () -> Unit,
) {
    entry<EvaluationsRoute> { EvaluationsScreen(onBack = back, onOpenSync = openSync) }
}
