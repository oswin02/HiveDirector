package de.oswaldpitscheider.hivedirector.feature.hives

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.ApiaryEditScreen
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.ApiaryListScreen
import java.util.UUID

/** Apiary list, reached from More. */
data object ApiaryListRoute : NavKey

/** Apiary edit; a null [id] creates a new apiary. */
data class ApiaryEditRoute(val id: UUID?) : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.hivesEntries(navigate: (NavKey) -> Unit, back: () -> Unit) {
    entry<ApiaryListRoute> {
        ApiaryListScreen(
            onAdd = { navigate(ApiaryEditRoute(null)) },
            onOpen = { navigate(ApiaryEditRoute(it)) },
            onBack = back,
        )
    }
    entry<ApiaryEditRoute> { route -> ApiaryEditScreen(id = route.id, onClose = back) }
}
