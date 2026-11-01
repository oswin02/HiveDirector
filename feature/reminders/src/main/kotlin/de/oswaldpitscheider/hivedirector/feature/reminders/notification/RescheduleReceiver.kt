package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import de.oswaldpitscheider.hivedirector.core.model.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

object RescheduleActions {
    /** RM-34: after these, all notifications are scheduled again. Registered in the manifest. */
    val ALL = listOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
    )
}

/** RM-34: schedules the notifications again after a restart, a time change, an app update or a new permission. */
@AndroidEntryPoint
class RescheduleReceiver : BroadcastReceiver() {
    @Inject
    lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RescheduleActions.ALL) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                scheduler.reschedule()
            } finally {
                pending.finish()
            }
        }
    }
}

/** The daily alarm of ADR 0022: shows what is due today, then sets the alarm for the next due day (RM-38). */
@AndroidEntryPoint
class DueAlarmReceiver : BroadcastReceiver() {
    @Inject
    lateinit var notifier: DueNotifier

    @Inject
    lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                notifier.showDueToday()
                scheduler.reschedule()
            } finally {
                pending.finish()
            }
        }
    }
}
