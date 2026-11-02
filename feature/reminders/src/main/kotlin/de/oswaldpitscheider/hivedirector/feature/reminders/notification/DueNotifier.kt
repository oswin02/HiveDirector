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
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.calculation.NotificationPlan
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import de.oswaldpitscheider.hivedirector.feature.reminders.due.DueItemsSource
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

/** Shows one notification per item due today when the daily alarm rings (RM-38, RM-36). */
class DueNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val source: DueItemsSource,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
    private val log: ErrorLog,
) {
    suspend fun showDueToday() {
        if (!allowed()) return
        val today = clock.now().atZone(zones.zone()).toLocalDate()
        val items = NotificationPlan.dueOn(source.items(today).first(), today)
        if (items.isEmpty()) return
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        items.forEach { item ->
            val id = item.notificationId()
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(UiR.drawable.ic_event_upcoming)
                .setContentTitle(context.getString(item.title()))
                .setContentText(item.text())
                .setContentIntent(openIntent(item.target(), id))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .build()
            try {
                manager.notify(id, notification)
            } catch (e: SecurityException) {
                // The permission was taken back in the meantime; the due overview still shows the item.
                log.error(ErrorArea.NOTIFICATIONS, e)
                return
            }
        }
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

    private fun DueItem.title(): Int = when (this) {
        is DueItem.InspectionDue -> R.string.reminders_notification_inspection
        is DueItem.WithdrawalEnds -> R.string.reminders_notification_withdrawal
        is DueItem.ReminderDue -> R.string.reminders_notification_reminder
    }

    private fun DueItem.text(): String = when (this) {
        is DueItem.InspectionDue -> colony.name ?: context.getString(UiR.string.core_ui_colony_without_name)
        is DueItem.WithdrawalEnds -> listOfNotNull(treatment.product, colony?.name).joinToString(" · ")
        is DueItem.ReminderDue -> listOfNotNull(reminder.title, colony?.name).joinToString(" · ")
    }

    private fun DueItem.target(): NotificationTarget = when (this) {
        is DueItem.InspectionDue -> NotificationTarget.Colony(colony.meta.id)
        is DueItem.WithdrawalEnds -> NotificationTarget.Colony(treatment.colonyId)
        is DueItem.ReminderDue -> NotificationTarget.Reminder(reminder.meta.id)
    }

    /** Stable per item, so a notification shown again replaces the earlier one. */
    private fun DueItem.notificationId(): Int = when (this) {
        is DueItem.InspectionDue -> "inspection/${colony.meta.id}"
        is DueItem.WithdrawalEnds -> "withdrawal/${treatment.meta.id}"
        is DueItem.ReminderDue -> "reminder/${reminder.meta.id}"
    }.hashCode()

    companion object {
        private const val CHANNEL_ID = "due"

        /** The channel users see in the system settings; creating it again changes nothing. */
        fun ensureChannel(context: Context) {
            val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.reminders_channel_name), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = context.getString(R.string.reminders_channel_description) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
