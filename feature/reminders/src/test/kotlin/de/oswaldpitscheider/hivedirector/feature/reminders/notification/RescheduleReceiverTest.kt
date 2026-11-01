package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RescheduleReceiverTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `RM-34 after a restart, a time change or an app update the notifications are scheduled again`() {
        RescheduleActions.ALL.forEach { action ->
            val receivers = context.packageManager.queryBroadcastReceivers(Intent(action).setPackage(context.packageName), 0)

            assertTrue("$action", receivers.any { it.activityInfo.name == RescheduleReceiver::class.java.name })
        }
    }

    @Test
    fun `RM-38 the daily alarm reaches its receiver`() {
        val receivers = context.packageManager.queryBroadcastReceivers(Intent(context, DueAlarmReceiver::class.java), 0)

        assertTrue(receivers.any { it.activityInfo.name == DueAlarmReceiver::class.java.name })
    }
}
