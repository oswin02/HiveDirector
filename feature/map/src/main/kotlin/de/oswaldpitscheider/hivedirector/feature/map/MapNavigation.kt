package de.oswaldpitscheider.hivedirector.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import java.util.UUID

/** Placing an apiary by a tap (AM-01, AM-02); the coordinates are the apiary's, when it has them. */
data class PickPositionRoute(val latitude: Double?, val longitude: Double?) : NavKey

/** All apiaries on one map (AM-04). */
data object ApiaryMapRoute : NavKey

/** The weather stations on a map (AM-13). Its name is the step "Screen StationMap" of the trail. */
data object StationMapRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.mapEntries(
    back: () -> Unit,
    openColonies: (apiaryId: UUID) -> Unit,
    rememberNavigate: @Composable () -> (String) -> Unit,
) {
    entry<PickPositionRoute> { route ->
        val latitude = route.latitude
        val longitude = route.longitude
        val start = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null
        PickPositionScreen(
            onClose = back,
            viewModel = hiltViewModel<PickPositionViewModel, PickPositionViewModel.Factory> { it.create(start) },
        )
    }
    entry<StationMapRoute> {
        // The same language as the list of stations (GD-07).
        val language = LocalConfiguration.current.locales[0].language
        StationMapScreen(
            onBack = back,
            viewModel = hiltViewModel<StationMapViewModel, StationMapViewModel.Factory> { it.create(language) },
        )
    }
    entry<ApiaryMapRoute> {
        ApiaryMapScreen(onBack = back, onOpenColonies = openColonies, rememberNavigate = rememberNavigate, viewModel = hiltViewModel())
    }
}
