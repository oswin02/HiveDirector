package de.oswaldpitscheider.hivedirector.navigation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.ReminderEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.NotificationTarget
import javax.inject.Inject

/** Keeps the back stack across configuration changes such as rotation; every screen shown goes to the trail (ER-08). */
@HiltViewModel
class AppNavigationViewModel @Inject constructor(log: ErrorLog) : ViewModel() {
    val backStack = AppBackStack { log.step(Steps.screen(screenName(it))) }

    /** RM-36: a colony opens in the Colonies tab, a reminder in the Due tab. */
    fun open(target: NotificationTarget) = when (target) {
        is NotificationTarget.Colony -> backStack.open(TopLevelDestination.COLONIES, ColonyDetailRoute(target.id))
        is NotificationTarget.Reminder -> backStack.open(TopLevelDestination.DUE, ReminderEditRoute(target.id))
    }
}
