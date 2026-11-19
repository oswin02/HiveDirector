package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** CF-02: the form of a colony formation; [motherColonyId] is the colony it was opened from, or null. */
data class ColonyFormationRoute(val motherColonyId: UUID? = null) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.formationEntries(back: () -> Unit) {
    entry<ColonyFormationRoute> { route -> FormationEditScreen(motherId = route.motherColonyId, onClose = back) }
}
