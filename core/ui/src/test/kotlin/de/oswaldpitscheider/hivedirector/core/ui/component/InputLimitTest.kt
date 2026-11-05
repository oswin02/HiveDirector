package de.oswaldpitscheider.hivedirector.core.ui.component

import org.junit.Assert.assertEquals
import org.junit.Test

class InputLimitTest {

    @Test
    fun `QR-41 a field takes no more than its limit, and a longer value from before can still be shortened`() {
        assertEquals("V-12345678901234567", limitInput("V-1234567890123456", "V-12345678901234567", 20))
        assertEquals("abcdefghijklmnopqrst", limitInput("abcdefghijklmnopqrst", "abcdefghijklmnopqrstu", 20))
        // A paste is cut at the limit.
        assertEquals("x".repeat(20), limitInput("", "x".repeat(30), 20))
        // A name of 25 characters from before stays, and deleting works.
        assertEquals("y".repeat(24), limitInput("y".repeat(25), "y".repeat(24), 20))
        assertEquals("y".repeat(25), limitInput("y".repeat(25), "y".repeat(26), 20))
    }
}
