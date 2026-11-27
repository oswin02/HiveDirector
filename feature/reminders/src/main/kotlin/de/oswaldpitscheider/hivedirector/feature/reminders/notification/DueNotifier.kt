package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueSummary
import de.oswaldpitscheider.hivedirector.core.model.calculation.NotificationPlan
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Shows one notification per item due today when the daily alarm rings (RM-38, RM-36). */
class DueNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val source: DueItemsSource,
    private val events: CalendarEventRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
    private val log: ErrorLog,
) {
    /** LO-11, RM-38: one notification that sums up what is due today; tapping it opens the due overview (RM-36), or the calendar on a day with only events (CA-05). */
    suspend fun showDueToday() {
        if (!allowed()) return
        val today = clock.now().atZone(zones.zone()).toLocalDate()
        val items = NotificationPlan.dueOn(source.items(today).first(), today)
        // CA-05: the events that start today are counted too, and a day with only events gets the notification.
        val starting = NotificationPlan.eventsOn(events.observeAll().first(), today)
        if (items.isEmpty() && starting.isEmpty()) return
        val summary = DueSummary.of(items, source.apiaryOfColonies().first(), starting.size)
        ensureChannel(context)
        val text = summary.text()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(UiR.drawable.ic_event_upcoming)
            .setContentTitle(context.getString(R.string.reminders_notification_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent(if (items.isEmpty()) NotificationTarget.Calendar else NotificationTarget.Due, NOTIFICATION_ID))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // The permission was taken back in the meantime; the due overview still shows the items.
            log.error(ErrorArea.NOTIFICATIONS, e)
        }
    }

    /** E.g. "34 inspections at 3 apiaries · 2 withdrawal periods end · 1 task"; parts without items are left out. */
    private fun DueSummary.text(): String {
        val res = context.resources
        val inspectionPart = if (inspections == 0) {
            null
        } else {
            listOfNotNull(
                res.getQuantityString(R.plurals.reminders_summary_inspections, inspections, inspections),
                if (apiaries > 0) res.getQuantityString(R.plurals.reminders_summary_apiaries, apiaries, apiaries) else null,
            ).joinToString(" ")
        }
        return listOfNotNull(
            inspectionPart,
            if (withdrawalEnds > 0) res.getQuantityString(R.plurals.reminders_summary_withdrawals, withdrawalEnds, withdrawalEnds) else null,
            if (outWinterings > 0) res.getQuantityString(R.plurals.reminders_summary_out_winterings, outWinterings, outWinterings) else null,
            if (tasks > 0) res.getQuantityString(R.plurals.reminders_summary_tasks, tasks, tasks) else null,
            if (events > 0) res.getQuantityString(R.plurals.reminders_summary_events, events, events) else null,
        ).joinToString(" · ")
    }

    /** RM-33: notifications need the permission on Android 13 and newer and must not be switched off. */
    private fun allowed(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openIntent(target: NotificationTarget, requestCode: Int): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent().setPackage(context.packageName)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            requestCode,
            target.applyTo(launch),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        private const val CHANNEL_ID = "due"

        /** One notification a day, so a new one replaces the one before. */
        private const val NOTIFICATION_ID = 1

        /** The channel users see in the system settings; creating it again changes nothing. */
        fun ensureChannel(context: Context) {
            val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.reminders_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = context.getString(R.string.reminders_channel_description) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
