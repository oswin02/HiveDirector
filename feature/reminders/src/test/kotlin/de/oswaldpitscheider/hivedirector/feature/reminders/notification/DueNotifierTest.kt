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
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.calendarEvent
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.task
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
    private val notifier = DueNotifier(context, data.source, data.events, TEST_CLOCK, TEST_ZONE, FakeErrorLog())

    private val linde = colony("Linde").copy(inspectionIntervalDays = 7)
    private val akazie = colony("Akazie")
    private val füttern = task("Füttern", "2026-10-31", akazie)

    init {
        data.colonies.colonies.value = listOf(linde, akazie)
        // Due today (31 October): the inspection of Linde, the withdrawal end of Akazie and the task.
        data.inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))
        data.treatments.treatments.value = listOf(treatment(akazie, "2026-10-21", withdrawalDays = 10, product = "Oxalsäure"))
        data.tasks.tasks.value = listOf(füttern, task("Überfällig", "2026-10-20"), task("Morgen", "2026-11-01"))
    }

    private fun show() = runBlocking { notifier.showDueToday() }

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private fun Notification.target() = NotificationTarget.from(shadowOf(contentIntent).savedIntent)

    @Test
    fun `LO-11 RM-38 one notification sums up the items due today, RM-39 overdue items are not counted`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        show()

        val shown = notifications.allNotifications.single()
        assertEquals("Due today", shown.title())
        assertEquals("1 inspection · 1 withdrawal period ends · 1 task", shown.text())
    }

    @Test
    fun `RM-44 with the inspection reminders off, the notification leaves out the inspections`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.settings.inspectionReminders.value = false

        show()

        assertEquals("1 withdrawal period ends · 1 task", notifications.allNotifications.single().text())
    }

    @Test
    fun `WA-04 limited to mine, the notification leaves out the tasks of others`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.tasks.tasks.value = listOf(füttern.copy(personId = java.util.UUID.randomUUID()))
        data.settings.onlyMine.value = true

        show()

        assertEquals("1 inspection · 1 withdrawal period ends", notifications.allNotifications.single().text())
    }

    @Test
    fun `LO-11 inspections are summed up with the number of their apiaries`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val orchard = apiary("Obstwiese")
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        data.hives.hives.value = listOf(v1)
        data.colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"))
        data.inspections.inspections.value = listOf(inspection(linde, "2026-10-24"))

        show()

        assertTrue(notifications.allNotifications.single().text().startsWith("1 inspection at 1 apiary"))
    }

    @Test
    fun `LO-11 RM-36 tapping the notification opens the due overview`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        show()

        assertEquals(NotificationTarget.Due, notifications.allNotifications.single().target())
    }

    @Test
    fun `CA-05 the events that start today are counted with the due items, one that runs on is not`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.events.events.value = listOf(
            calendarEvent("Treffen", "2026-10-31"),
            calendarEvent("Wanderung", "2026-10-31", end = "2026-11-10", time = "07:00"),
            calendarEvent("Läuft", "2026-10-30", end = "2026-11-02"),
        )

        show()

        assertEquals("1 inspection · 1 withdrawal period ends · 1 task · 2 events", notifications.allNotifications.single().text())
        assertEquals(NotificationTarget.Due, notifications.allNotifications.single().target())
    }

    @Test
    fun `CA-05 a day with only events gets the notification, and tapping it opens the calendar`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.inspections.inspections.value = emptyList()
        data.colonies.colonies.value = emptyList()
        data.treatments.treatments.value = emptyList()
        data.tasks.tasks.value = emptyList()
        data.events.events.value = listOf(calendarEvent("Versammlung", "2026-10-31", time = "20:00"))

        show()

        val shown = notifications.allNotifications.single()
        assertEquals("1 event", shown.text())
        assertEquals(NotificationTarget.Calendar, shown.target())
    }

    @Test
    fun `CA-05 without anything due and without an event that starts today nothing is shown`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        data.colonies.colonies.value = emptyList()
        data.tasks.tasks.value = emptyList()
        data.treatments.treatments.value = emptyList()
        data.events.events.value = listOf(calendarEvent("Gestern", "2026-10-30"), calendarEvent("Läuft", "2026-10-30", end = "2026-11-02"))

        show()

        assertTrue(notifications.allNotifications.isEmpty())
    }

    @Test
    fun `RM-33 without the notification permission nothing is shown and nothing fails`() {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        show()

        assertTrue(notifications.allNotifications.isEmpty())
    }
}
