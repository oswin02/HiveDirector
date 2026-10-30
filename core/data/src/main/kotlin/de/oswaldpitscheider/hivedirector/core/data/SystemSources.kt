package de.oswaldpitscheider.hivedirector.core.data

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import java.time.Instant
import java.util.UUID

/** The device's clock. Domain code gets it as [Clock] and never reads the system clock itself. */
object SystemClock : Clock {
    override fun now(): Instant = Instant.now()
}

/** Random (version 4) UUIDs for new records. */
object RandomIdGenerator : IdGenerator {
    override fun newId(): UUID = UUID.randomUUID()
}
