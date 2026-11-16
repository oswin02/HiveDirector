package de.oswaldpitscheider.hivedirector.core.model.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

// BU-15: the business start page warns when the business folder has not synced for 14 days.
class BusinessFolderHintTest {

    private val now = Instant.parse("2026-11-16T10:00:00Z")

    @Test
    fun `BU-15 a business folder that synced within 14 days gives no hint`() {
        assertNull(BusinessFolderHint.of(connected = true, lastSync = now.minus(Duration.ofDays(14)), now = now))
    }

    @Test
    fun `BU-15 a business folder without a sync for more than 14 days gives the date of its last state`() {
        val last = now.minus(Duration.ofDays(14)).minusSeconds(1)

        assertEquals(BusinessFolderHint(last), BusinessFolderHint.of(connected = true, lastSync = last, now = now))
    }

    @Test
    fun `BU-15 without a connected folder or before its first sync there is no hint`() {
        assertNull(BusinessFolderHint.of(connected = false, lastSync = now.minus(Duration.ofDays(30)), now = now))
        assertNull(BusinessFolderHint.of(connected = true, lastSync = null, now = now))
    }
}
