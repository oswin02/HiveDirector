package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant

class ErrorLogContentTest {

    private val now = Instant.parse("2026-11-02T12:00:00Z")

    private fun error(at: Instant, kind: String = "java.io.IOException") =
        ErrorEntry(at = at, appVersion = "0.10.0", area = ErrorArea.SYNC, kind = kind, message = null, stackTrace = "")

    @Test
    fun `ER-04 the log keeps the newest 200 errors`() {
        var content = ErrorLogContent.EMPTY
        repeat(205) { content = content.withError(error(now.minusSeconds(205L - it), kind = "E$it"), now) }

        assertEquals(200, content.errors.size)
        assertEquals("E5", content.errors.first().kind)
        assertEquals("E204", content.errors.last().kind)
    }

    @Test
    fun `ER-04 errors older than 30 days are dropped`() {
        val old = error(now.minus(Duration.ofDays(30)).minusSeconds(1), kind = "old")
        val edge = error(now.minus(Duration.ofDays(30)), kind = "edge")

        val content = ErrorLogContent(errors = listOf(old, edge)).withError(error(now, kind = "new"), now)

        assertEquals(listOf("edge", "new"), content.errors.map { it.kind })
    }

    @Test
    fun `ER-04 opening an old log drops what has expired since`() {
        val content = ErrorLogContent(errors = listOf(error(now.minus(Duration.ofDays(31))), error(now)))

        assertEquals(listOf(now), content.pruned(now).errors.map { it.at })
    }

    @Test
    fun `ER-08 the trail keeps the last 50 steps`() {
        var content = ErrorLogContent.EMPTY
        repeat(55) { content = content.withStep(TrailEntry(now.plusSeconds(it.toLong()), "Screen S$it")) }

        assertEquals(50, content.trail.size)
        assertEquals("Screen S5", content.trail.first().action)
        assertEquals("Screen S54", content.trail.last().action)
    }

    @Test
    fun `ER-08 the trail stays when errors expire`() {
        val content = ErrorLogContent(errors = listOf(error(now.minus(Duration.ofDays(40)))), trail = listOf(TrailEntry(now, "Sync started")))

        assertEquals(listOf("Sync started"), content.pruned(now).trail.map { it.action })
    }
}
