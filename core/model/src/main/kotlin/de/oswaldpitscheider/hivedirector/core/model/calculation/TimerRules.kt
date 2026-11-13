package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import java.time.Duration
import java.time.Instant

/** TT-03: what a stopped timer gives. */
object TimerRules {
    private val OLDEST = Duration.ofMinutes(TimeEntry.MAX_MINUTES.toLong())

    /**
     * The elapsed time of [timer] at [now] in whole minutes, rounded up, at least 1. Null when the timer is older than
     * 24 hours: it is not turned into an entry, the duration is asked for instead.
     */
    fun minutes(timer: RunningTimer, now: Instant): Int? {
        val elapsed = Duration.between(timer.startedAt, now)
        if (elapsed > OLDEST) return null
        if (elapsed.isNegative) return 1
        val seconds = elapsed.seconds + if (elapsed.nano > 0) 1 else 0
        return ((seconds + 59) / 60).toInt().coerceAtLeast(1)
    }
}
