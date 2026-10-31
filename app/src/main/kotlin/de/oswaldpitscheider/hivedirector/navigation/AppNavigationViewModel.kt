package de.oswaldpitscheider.hivedirector.navigation

import androidx.lifecycle.ViewModel

/** Keeps the back stack across configuration changes such as rotation. */
class AppNavigationViewModel : ViewModel() {
    val backStack = AppBackStack()
}
