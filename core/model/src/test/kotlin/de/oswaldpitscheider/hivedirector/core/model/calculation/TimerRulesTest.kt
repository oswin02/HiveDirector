package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant

// TT-03: the timer.
class TimerRulesTest {

    private val start = Instant.parse("2026-08-01T08:00:00Z")
    private val timer = RunningTimer(start, ActivityType.INSPECTION, apiaryId = null)

    @Test
    fun `TT-03 the elapsed time is rounded up to whole minutes`() {
        assertEquals(1, TimerRules.minutes(timer, start.plusSeconds(1)))
        assertEquals(1, TimerRules.minutes(timer, start.plusSeconds(60)))
        assertEquals(2, TimerRules.minutes(timer, start.plusSeconds(61)))
        assertEquals(90, TimerRules.minutes(timer, start.plusSeconds(90 * 60L)))
    }

    @Test
    fun `TT-03 a timer stopped at once still counts one minute`() {
        assertEquals(1, TimerRules.minutes(timer, start))
    }

    @Test
    fun `TT-03 a timer older than 24 hours is not turned into an entry`() {
        assertEquals(1440, TimerRules.minutes(timer, start.plusSeconds(24 * 3600L)))
        assertNull(TimerRules.minutes(timer, start.plusSeconds(24 * 3600L + 1)))
    }

    @Test
    fun `TT-03 a clock set back does not give a negative time`() {
        assertEquals(1, TimerRules.minutes(timer, start.minusSeconds(300)))
    }
}
