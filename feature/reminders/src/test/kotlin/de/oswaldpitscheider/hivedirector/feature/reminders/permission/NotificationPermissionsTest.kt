package de.oswaldpitscheider.hivedirector.feature.reminders.permission

import android.Manifest
import android.app.Application
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
class NotificationPermissionsTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val permissions = NotificationPermissions(context)

    @Before
    fun allowAll() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun `RM-33 on Android 13 and newer the notification permission is asked for first`() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        assertEquals(PermissionStep.NOTIFICATIONS, permissions.missing())
        assertEquals(false, permissions.notificationsAllowed())
    }

    @Test
    fun `RM-32 with notifications allowed the exact alarm permission is asked for`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        assertEquals(PermissionStep.ALARMS, permissions.missing())
        assertEquals(false, permissions.alarmsAllowed())
    }

    @Test
    fun `RM-32 and RM-33 nothing is asked for when both are allowed`() {
        assertNull(permissions.missing())
    }

    @Test
    @Config(sdk = [32])
    fun `RM-33 before Android 13 notifications need no runtime permission`() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertNull(permissions.missing())
    }

    @Test
    fun `RM-32 the exact alarm permission is granted in the system screen of this app`() {
        val intent = permissions.alarmSettingsIntent()

        assertEquals(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, intent.action)
        assertEquals("package:${context.packageName}", intent.dataString)
    }
}
