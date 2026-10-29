package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant

/** Source of the current time. Domain code never reads the system clock directly. */
fun interface Clock {
    fun now(): Instant
}
