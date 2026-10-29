package de.oswaldpitscheider.hivedirector.core.model

import java.time.Duration
import java.time.Instant
import java.util.UUID

class FixedClock(var instant: Instant) : Clock {
    override fun now(): Instant = instant

    fun advanceBy(duration: Duration) {
        instant += duration
    }
}

/** Returns predictable UUIDs 00000000-0000-0000-0000-000000000001, …002, and so on. */
class SequentialIdGenerator : IdGenerator {
    private var next = 1L

    override fun newId(): UUID = UUID(0L, next++)
}

class FixedDeviceIdProvider(private val id: UUID) : DeviceIdProvider {
    override suspend fun deviceId(): UUID = id
}
