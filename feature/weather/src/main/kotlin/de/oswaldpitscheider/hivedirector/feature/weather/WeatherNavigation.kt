package de.oswaldpitscheider.hivedirector.feature.weather

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/** The screen "Growing degree sum" (GD-06). Its name is the step "Screen Weather" of the trail (GD-20). */
data object WeatherRoute : NavKey

/** The choice of a station (GD-07). */
data object WeatherStationsRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.weatherEntries(navigate: (NavKey) -> Unit, back: () -> Unit, openStationMap: () -> Unit) {
    entry<WeatherRoute> { WeatherScreen(onChooseStation = { navigate(WeatherStationsRoute) }, onBack = back) }
    entry<WeatherStationsRoute> { StationChoiceScreen(onBack = back, onOpenMap = openStationMap) }
}
