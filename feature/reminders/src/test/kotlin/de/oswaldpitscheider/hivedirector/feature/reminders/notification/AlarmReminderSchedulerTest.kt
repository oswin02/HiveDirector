package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import android.app.AlarmManager
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.calendarEvent
import de.oswaldpitscheider.hivedirector.core.testing.task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Instant
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class AlarmReminderSchedulerTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val data = FakeDueData()
    private val scheduler = AlarmReminderScheduler(context, data.source, data.events, data.settings, TEST_CLOCK, TEST_ZONE)

    @Before
    fun allowExactAlarms() {
        // Granted by the user in the system settings; the test that takes it away sets it itself.
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    private fun reschedule() = runBlocking { scheduler.reschedule() }

    private val nextAlarm: Instant? get() = alarms.peekNextScheduledAlarm()?.triggerAtMs?.let(Instant::ofEpochMilli)

    @Test
    fun `RM-30 and RM-31 an exact alarm is set on the device for the reminder time of the next due day`() {
        data.tasks.tasks.value = listOf(task("Füttern", "2026-11-03"), task("Gläser", "2026-11-02"))

        reschedule()

        assertEquals(Instant.parse("2026-11-02T08:00:00Z"), nextAlarm)
        assertEquals(AlarmManager.RTC_WAKEUP, alarms.peekNextScheduledAlarm()!!.getType())
        assertEquals(1, alarms.scheduledAlarms.size)
    }

    @Test
    fun `CA-05 the alarm rings at the reminder time on the day an event starts, also when nothing is due that day`() {
        data.tasks.tasks.value = listOf(task("Füttern", "2026-11-05"))
        data.events.events.value = listOf(calendarEvent("Versammlung", "2026-11-03", time = "20:00"))

        reschedule()

        assertEquals(Instant.parse("2026-11-03T08:00:00Z"), nextAlarm)
    }

    @Test
    fun `RM-31 the alarm follows the time of day from the settings`() {
        data.tasks.tasks.value = listOf(task("Gläser", "2026-11-02"))
        data.settings.reminderTime.value = LocalTime.of(19, 30)

        reschedule()

        assertEquals(Instant.parse("2026-11-02T19:30:00Z"), nextAlarm)
    }

    @Test
    fun `RM-35 rescheduling replaces the alarm with one from the current data`() {
        val gläser = task("Gläser", "2026-11-02")
        data.tasks.tasks.value = listOf(gläser, task("Füttern", "2026-11-05"))
        reschedule()

        data.tasks.tasks.value = listOf(task("Füttern", "2026-11-05"))
        reschedule()

        assertEquals(Instant.parse("2026-11-05T08:00:00Z"), nextAlarm)
        assertEquals(1, alarms.scheduledAlarms.size)

        data.tasks.tasks.value = emptyList()
        reschedule()

        assertNull(nextAlarm)
    }

    @Test
    fun `RM-39 today's items after the reminder time are not scheduled again`() {
        // TEST_CLOCK is 10:00 on 31 October.
        data.tasks.tasks.value = listOf(task("Heute", "2026-10-31"), task("Überfällig", "2026-10-20"))

        reschedule()

        assertNull(nextAlarm)
    }

    @Test
    fun `RM-32 without the exact alarm permission no alarm is set and nothing fails`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        data.tasks.tasks.value = listOf(task("Gläser", "2026-11-02"))

        reschedule()

        assertNull(nextAlarm)
    }
}
