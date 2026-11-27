package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ReminderScheduler
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * RM-35: reschedules the notifications whenever the data behind them or the reminder time changes.
 * Every change, local or from a sync, reaches the repositories, so this covers both.
 */
class ReminderRescheduling @Inject constructor(
    private val source: DueItemsSource,
    private val events: CalendarEventRepository,
    private val settings: SettingsRepository,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) {
    fun start(scope: CoroutineScope) {
        scope.launch {
            // The items only signal a change here; the scheduler calculates them anew for the current day.
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            combine(source.items(today), events.observeAll(), settings.reminderTime) { _, _, _ -> }.collectLatest { scheduler.reschedule() }
        }
    }
}
