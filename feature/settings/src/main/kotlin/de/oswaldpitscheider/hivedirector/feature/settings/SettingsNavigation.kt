package de.oswaldpitscheider.hivedirector.feature.settings

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

data object SettingsRoute : NavKey

/**
 * Screens of this feature, wired into the app's navigation by `:app` (ADR 0018). [permissions] shows the
 * notification permissions, which belong to another feature.
 */
fun EntryProviderScope<NavKey>.settingsEntries(back: () -> Unit, permissions: @Composable () -> Unit) {
    entry<SettingsRoute> { SettingsScreen(onClose = back, permissions = permissions) }
}
