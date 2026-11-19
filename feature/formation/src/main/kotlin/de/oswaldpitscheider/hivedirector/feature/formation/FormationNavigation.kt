package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import java.util.UUID

/** CF-02: the form of a colony formation; [motherColonyId] is the colony it was opened from, or null. */
data class ColonyFormationRoute(val motherColonyId: UUID? = null) : NavKey

/** CF-12: the list of the formed colonies. */
data object FormedColoniesRoute : NavKey

/** CF-13: a saved formation. */
data class FormationRoute(val id: UUID) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [openColony] opens the colony detail of another feature. */
fun EntryProviderScope<NavKey>.formationEntries(navigate: (NavKey) -> Unit, back: () -> Unit, openColony: (UUID) -> Unit) {
    entry<ColonyFormationRoute> { route -> FormationEditScreen(motherId = route.motherColonyId, onClose = back) }
    entry<FormedColoniesRoute> { FormedColoniesScreen(onBack = back, onOpen = { navigate(FormationRoute(it)) }) }
    entry<FormationRoute> { route -> FormationScreen(id = route.id, onClose = back, onOpenColony = openColony) }
}
