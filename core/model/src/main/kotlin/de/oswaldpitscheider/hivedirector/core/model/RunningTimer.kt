package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant
import java.util.UUID

/** TT-03: the timer of the time tracking that runs on this device. Device state, one at a time. */
data class RunningTimer(
    val startedAt: Instant,
    val activity: ActivityType,
    val apiaryId: UUID? = null,
)
