package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

class ErrorReportTest {

    private val zone = ZoneId.of("Europe/Rome")
    private val device = ReportDevice(appVersion = "0.10.0", android = "15 (API 35)", phone = "Google Pixel 8")
    private val now = Instant.parse("2026-11-02T13:03:00Z")

    private val content = ErrorLogContent(
        errors = listOf(
            ErrorEntry(Instant.parse("2026-11-02T12:58:12Z"), "0.10.0", ErrorArea.SYNC_FOLDER, "java.io.FileNotFoundException", "<address> not found", "\tat a.B.c(B.kt:1)"),
            ErrorEntry(Instant.parse("2026-11-02T12:59:00Z"), "0.10.0", ErrorArea.SYNC, "Problem", "Sync file damaged", ""),
        ),
        trail = listOf(
            TrailEntry(Instant.parse("2026-11-02T12:57:40Z"), "Screen Sync"),
            TrailEntry(Instant.parse("2026-11-02T12:57:41Z"), "Sync started"),
        ),
    )

    @Test
    fun `ER-01 and ER-05 the report starts with the phone, the version and the address`() {
        val lines = ErrorReport.text(content, device, now, zone).lines()

        assertEquals(
            listOf(
                "HiveDirector error report",
                "Created: 2026-11-02 14:03 (Europe/Rome)",
                "App version: 0.10.0",
                "Android: 15 (API 35)",
                "Phone: Google Pixel 8",
                "Send to: hivedirector@proton.me",
            ),
            lines.take(6),
        )
    }

    @Test
    fun `ER-01 each error shows time, area, version, kind, message and stack trace`() {
        val text = ErrorReport.text(content, device, now, zone)

        assertTrue(
            text.contains(
                "Errors (2)\n" +
                    "2026-11-02 13:58:12  Sync folder  0.10.0\n" +
                    "  java.io.FileNotFoundException: <address> not found\n" +
                    "  \tat a.B.c(B.kt:1)\n" +
                    "2026-11-02 13:59:00  Sync  0.10.0\n" +
                    "  Problem: Sync file damaged\n",
            ),
            text,
        )
    }

    @Test
    fun `ER-08 the steps follow the errors, oldest first`() {
        val text = ErrorReport.text(content, device, now, zone)

        assertTrue(
            text.endsWith(
                "Steps before (last 50)\n" +
                    "2026-11-02 13:57:40  Screen Sync\n" +
                    "2026-11-02 13:57:41  Sync started\n",
            ),
            text,
        )
        assertTrue(text.indexOf("Errors (2)") < text.indexOf("Steps before"))
    }

    @Test
    fun `ER-05 the report file has a fixed name`() {
        assertEquals("hivedirector-error-report.txt", ErrorReport.FILE_NAME)
    }
}
