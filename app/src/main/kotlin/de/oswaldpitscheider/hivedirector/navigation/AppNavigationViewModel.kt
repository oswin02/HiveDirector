package de.oswaldpitscheider.hivedirector.navigation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.NotificationTarget
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanLinkRoute
import javax.inject.Inject

/** Keeps the back stack across configuration changes such as rotation; every screen shown goes to the trail (ER-08). */
@HiltViewModel
class AppNavigationViewModel @Inject constructor(log: ErrorLog) : ViewModel() {
    val backStack = AppBackStack { log.step(Steps.screen(screenName(it))) }

    /** LO-11, RM-36: the daily notification opens the due overview. */
    fun open(target: NotificationTarget) = when (target) {
        NotificationTarget.Due -> backStack.select(TopLevelDestination.DUE)
    }

    /** QR-26: a label's link opened outside the app is handled like a scan, above the start screen. */
    fun openLabelLink(link: String) = backStack.open(TopLevelDestination.START, ScanLinkRoute(link))
}
