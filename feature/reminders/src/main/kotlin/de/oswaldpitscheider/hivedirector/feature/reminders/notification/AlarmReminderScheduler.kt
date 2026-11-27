package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ReminderScheduler
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.NotificationPlan
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Keeps the single exact alarm of ADR 0022: the reminder time on the next day with something due
 * (RM-30, RM-31). Without the exact alarm permission no alarm is set; the due overview still shows
 * everything (RM-32).
 */
class AlarmReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val source: DueItemsSource,
    private val events: CalendarEventRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ReminderScheduler {

    override suspend fun reschedule() {
        val zone = zones.zone()
        val now = clock.now()
        val items = source.items(now.atZone(zone).toLocalDate()).first()
        val next = NotificationPlan.nextAlarm(items, settings.reminderTime.first(), now, zone, events.observeAll().first())
        val alarms = context.getSystemService(AlarmManager::class.java)
        val alarm = alarmIntent(context)
        alarms.cancel(alarm)
        if (next != null && alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toEpochMilli(), alarm)
        }
    }

    private companion object {
        fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, DueAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
