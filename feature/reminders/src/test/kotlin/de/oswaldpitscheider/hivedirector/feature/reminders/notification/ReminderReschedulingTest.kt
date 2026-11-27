package de.oswaldpitscheider.hivedirector.feature.reminders.notification

import de.oswaldpitscheider.hivedirector.core.model.ReminderScheduler
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.calendarEvent
import de.oswaldpitscheider.hivedirector.core.testing.task
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderReschedulingTest {

    private val data = FakeDueData()
    private var reschedules = 0
    private val scheduler = ReminderScheduler { reschedules++ }

    private fun TestScope.started() =
        ReminderRescheduling(data.source, data.events, data.settings, scheduler, TEST_CLOCK, TEST_ZONE).also { it.start(backgroundScope) }

    @Test
    fun `RM-35 CA-05 every local change, a new reminder time and a new event reschedule the notifications`() = runTest {
        started()
        runCurrent()
        assertEquals(1, reschedules)

        data.tasks.tasks.value = listOf(task("Gläser", "2026-11-02"))
        runCurrent()
        assertEquals(2, reschedules)

        data.settings.reminderTime.value = LocalTime.of(18, 0)
        runCurrent()
        assertEquals(3, reschedules)

        data.events.events.value = listOf(calendarEvent("Versammlung", "2026-11-03"))
        runCurrent()
        assertEquals(4, reschedules)
    }
}
