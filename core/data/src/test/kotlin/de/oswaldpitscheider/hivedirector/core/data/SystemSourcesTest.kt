package de.oswaldpitscheider.hivedirector.core.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class SystemSourcesTest {

    @Test
    fun `the system clock returns the current time`() {
        val before = Instant.now()
        val now = SystemClock.now()

        assertTrue(!now.isBefore(before) && !now.isAfter(Instant.now()), "$now")
    }

    @Test
    fun `new ids are random version 4 UUIDs and do not repeat`() {
        val ids = List(1000) { RandomIdGenerator.newId() }

        assertEquals(1000, ids.toSet().size)
        assertTrue(ids.all { it.version() == 4 })
    }
}
