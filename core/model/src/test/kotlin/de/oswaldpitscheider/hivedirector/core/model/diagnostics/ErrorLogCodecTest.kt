package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

class ErrorLogCodecTest {

    private val content = ErrorLogContent(
        errors = listOf(
            ErrorEntry(Instant.parse("2026-11-02T12:58:12.345Z"), "0.10.0", ErrorArea.NOTIFICATIONS, "java.lang.SecurityException", null, "\tat a.B.c(B.kt:1)"),
        ),
        trail = listOf(TrailEntry(Instant.parse("2026-11-02T12:57:40Z"), "Changed inspections")),
    )

    @Test
    fun `ER-01 the log is stored and read back unchanged`() {
        assertEquals(content, ErrorLogCodec.decode(ErrorLogCodec.encode(content)))
    }

    @Test
    fun `ER-04 an unreadable log is replaced by an empty one`() {
        assertEquals(ErrorLogContent.EMPTY, ErrorLogCodec.decode("{ not json"))
        assertEquals(ErrorLogContent.EMPTY, ErrorLogCodec.decode("""{"errors":[{"area":"UNKNOWN"}],"trail":[]}"""))
    }
}
