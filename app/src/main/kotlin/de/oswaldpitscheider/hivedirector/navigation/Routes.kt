package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.NavKey

/** Start screen of the Business tab (BU-01). */
data object BusinessRoute : NavKey

/** Start screen of the More tab; the other tabs start with routes of their features. */
data object MoreRoute : NavKey
