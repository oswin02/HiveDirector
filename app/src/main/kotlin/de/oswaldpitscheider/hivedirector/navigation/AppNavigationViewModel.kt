package de.oswaldpitscheider.hivedirector.navigation

import androidx.lifecycle.ViewModel
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.ReminderEditRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.NotificationTarget

/** Keeps the back stack across configuration changes such as rotation. */
class AppNavigationViewModel : ViewModel() {
    val backStack = AppBackStack()

    /** RM-36: a colony opens in the Colonies tab, a reminder in the Due tab. */
    fun open(target: NotificationTarget) = when (target) {
        is NotificationTarget.Colony -> backStack.open(TopLevelDestination.COLONIES, ColonyDetailRoute(target.id))
        is NotificationTarget.Reminder -> backStack.open(TopLevelDestination.DUE, ReminderEditRoute(target.id))
    }
}
