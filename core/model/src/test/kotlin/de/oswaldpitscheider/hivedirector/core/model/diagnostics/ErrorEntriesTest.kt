package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Instant

class ErrorEntriesTest {

    private val at = Instant.parse("2026-11-02T12:00:00Z")

    @Test
    fun `ER-01 an entry holds time, version, area, kind, message and stack trace`() {
        val error = IOException("read failed")

        val entry = ErrorEntries.of(ErrorArea.SYNC_FOLDER, error, at, "0.10.0")

        assertEquals(at, entry.at)
        assertEquals("0.10.0", entry.appVersion)
        assertEquals(ErrorArea.SYNC_FOLDER, entry.area)
        assertEquals("java.io.IOException", entry.kind)
        assertEquals("read failed", entry.message)
        assertTrue(entry.stackTrace.contains("at de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorEntriesTest"))
    }

    @Test
    fun `ER-01 the cause of an error is part of the stack trace`() {
        val error = IllegalStateException("outer", IOException("inner"))

        val entry = ErrorEntries.of(ErrorArea.LABELS, error, at, "0.10.0")

        assertTrue(entry.stackTrace.contains("Caused by: java.io.IOException: inner\n\tat de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorEntriesTest"), entry.stackTrace)
    }

    @Test
    fun `ER-02 addresses in the message and the stack trace are replaced`() {
        val error = IOException("no access to content://provider/tree/Imkerei", SecurityException("denied for file:///sdcard/Bienen"))

        val entry = ErrorEntries.of(ErrorArea.SYNC_FOLDER, error, at, "0.10.0")

        assertEquals("no access to <address>", entry.message)
        assertFalse(entry.stackTrace.contains("Imkerei"))
        assertFalse(entry.stackTrace.contains("Bienen"))
    }

    @Test
    fun `ER-01 a very long stack trace is cut, each cause keeps its own lines`() {
        fun deep(n: Int): Nothing = if (n == 0) throw IllegalStateException("deep") else deep(n - 1)
        val error = runCatching { deep(200) }.exceptionOrNull()!!

        val entry = ErrorEntries.of(ErrorArea.CRASH, error, at, "0.10.0")

        assertEquals(ErrorEntries.MAX_FRAMES + 1, entry.stackTrace.lines().size)
        assertTrue(entry.stackTrace.lines().last().matches(Regex("""\t\.\.\. \d+ more""")), entry.stackTrace.lines().last())
    }

    @Test
    fun `ER-03 a problem without an exception has a description and no stack trace`() {
        val entry = ErrorEntries.problem(ErrorArea.SYNC, "Sync file damaged: no format", at, "0.10.0")

        assertEquals("Problem", entry.kind)
        assertEquals("Sync file damaged: no format", entry.message)
        assertEquals("", entry.stackTrace)
    }
}
