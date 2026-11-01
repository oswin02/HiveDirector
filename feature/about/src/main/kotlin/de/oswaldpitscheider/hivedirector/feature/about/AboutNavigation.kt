package de.oswaldpitscheider.hivedirector.feature.about

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

data object AboutRoute : NavKey

/** Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). */
fun EntryProviderScope<NavKey>.aboutEntries(back: () -> Unit) {
    entry<AboutRoute> { AboutScreen(onClose = back) }
}
