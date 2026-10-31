package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.NavKey

// Start screens of the tabs. Colonies, Hives and More move to :feature:hives with their first screen.
data object ColoniesRoute : NavKey
data object HivesRoute : NavKey
data object DueRoute : NavKey
data object MoreRoute : NavKey
data object ScannerRoute : NavKey
