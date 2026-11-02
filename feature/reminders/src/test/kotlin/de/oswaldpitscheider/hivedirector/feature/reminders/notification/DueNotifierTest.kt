package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.reminder
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class DueNotifierTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val data = FakeDueData()
    private val notifier = DueNotifier(context, data.source, TEST_CLOCK, TEST_ZONE, FakeErrorLog())

    private val linde = colony("Linde").copy(inspectionIntervalDays = 7)
    private val akazie = colony("Akazie")
    private val füttern = reminder("Füttern", "2026-10-31", akazie)

    init {
        data.colonies.colonies.value = listOf(linde, akazie)
        // Due today (31 October): the inspection of Linde, the withdrawal end of Akazie and the reminder.
        data.inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))
        data.treatments.treatments.value = listOf(treatment(akazie, "2026-10-21", withdrawalDays = 10, product = "Oxalsäure"))
        data.reminders.reminders.value = listOf(füttern, reminder("Überfällig", "2026-10-20"), reminder("Morgen", "2026-11-01"))
    }

    private fun show() = runBlocking { notifier.showDueToday() }

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private fun Notification.target() = NotificationTarget.from(shadowOf(contentIntent).savedIntent)

    @Test
    fun `RM-38 one notification per item due today, RM-39 overdue items are not notified`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        show()

        val shown = notifications.allNotifications.sortedBy { it.title() }
        assertEquals(listOf("Inspection due", "Reminder", "Withdrawal period ends"), shown.map { it.title() })
        assertEquals(listOf("Linde", "Füttern · Akazie", "Oxalsäure · Akazie"), shown.map { it.text() })
    }

    @Test
    fun `RM-36 tapping a notification opens the colony or the reminder`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        show()

        val byTitle = notifications.allNotifications.associateBy { it.title() }
        assertEquals(NotificationTarget.Colony(linde.meta.id), byTitle.getValue("Inspection due").target())
        assertEquals(NotificationTarget.Colony(akazie.meta.id), byTitle.getValue("Withdrawal period ends").target())
        assertEquals(NotificationTarget.Reminder(füttern.meta.id), byTitle.getValue("Reminder").target())
    }

    @Test
    fun `RM-33 without the notification permission nothing is shown and nothing fails`() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        show()

        assertTrue(notifications.allNotifications.isEmpty())
    }
}
