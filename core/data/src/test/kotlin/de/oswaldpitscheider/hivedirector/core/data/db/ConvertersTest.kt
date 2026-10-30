package de.oswaldpitscheider.hivedirector.core.data.db

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `UUIDs are stored as their text form`() {
        val id = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")

        assertEquals("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f", converters.uuidToText(id))
        assertEquals(id, converters.textToUuid("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f"))
    }

    @Test
    fun `dates are stored as ISO text, so they sort as text`() {
        assertEquals("2026-06-15", converters.dateToText(LocalDate.of(2026, 6, 15)))
        assertEquals(LocalDate.of(2026, 6, 15), converters.textToDate("2026-06-15"))
    }

    @Test
    fun `points in time are stored as epoch milliseconds`() {
        val instant = Instant.parse("2026-06-15T08:30:00.123Z")

        assertEquals(instant.toEpochMilli(), converters.instantToMillis(instant))
        assertEquals(instant, converters.millisToInstant(instant.toEpochMilli()))
    }

    @Test
    fun `null stays null`() {
        assertNull(converters.uuidToText(null))
        assertNull(converters.textToUuid(null))
        assertNull(converters.dateToText(null))
        assertNull(converters.textToDate(null))
        assertNull(converters.instantToMillis(null))
        assertNull(converters.millisToInstant(null))
    }
}
