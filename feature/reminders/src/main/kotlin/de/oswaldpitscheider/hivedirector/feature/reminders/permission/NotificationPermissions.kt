package de.oswaldpitscheider.hivedirector.feature.reminders.permission

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

/** The permission the app asks for next, in this order (RM-33, then RM-32). */
enum class PermissionStep { NOTIFICATIONS, ALARMS }

/** Reads the state of the notification permissions and opens the system screens to grant them. */
class NotificationPermissions(private val context: Context) {

    /** RM-33: Android 13 and newer ask at runtime; on every version the user can switch them off. */
    fun notificationsAllowed(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** RM-32: needed for the notification at the chosen time. */
    fun alarmsAllowed(): Boolean = context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun missing(): PermissionStep? = when {
        !notificationsAllowed() -> PermissionStep.NOTIFICATIONS
        !alarmsAllowed() -> PermissionStep.ALARMS
        else -> null
    }

    /** Whether Android shows its own dialog for notifications; otherwise they are switched on in the settings. */
    fun asksForNotifications(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun alarmSettingsIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())

    fun notificationSettingsIntent(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
}
