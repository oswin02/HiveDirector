package de.oswaldpitscheider.hivedirector.feature.about

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorEntry
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogContent
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorReport
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ReportDevice
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.TrailEntry
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.ZoneId

class AboutViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val room = ThirdPartyLibrary("Room", "2.8.5", listOf(LibraryLicense("Apache License 2.0", "Apache text")))
    private val zxing = ThirdPartyLibrary("ZXing Core", "3.5.4", listOf(LibraryLicense("Apache License 2.0", null)))
    private val activity = ThirdPartyLibrary("activity-compose", "1.13.0", emptyList())

    private val source = object : AboutSource {
        override fun versionName() = "0.8.0"
        override fun licenseText() = "HiveDirector – Proprietary License"
        override fun libraries() = listOf(zxing, room, activity)
    }

    private val log = FakeErrorLog()
    private val device = ReportDevice("0.10.0", "15 (API 35)", "Google Pixel 8")
    private val now = Instant.parse("2026-11-02T13:03:00Z")
    private val zone = ZoneId.of("Europe/Rome")

    private fun about() = AboutViewModel(source, log, device, Clock { now }) { zone }

    private val logged = ErrorLogContent(
        errors = listOf(
            ErrorEntry(now.minusSeconds(60), "0.10.0", ErrorArea.SYNC, "Problem", "Sync file damaged: no JSON object", ""),
            ErrorEntry(now.minusSeconds(30), "0.10.0", ErrorArea.LABELS, "java.io.IOException", "no space left", "\tat a.B.c(B.kt:1)"),
        ),
        trail = listOf(TrailEntry(now.minusSeconds(90), "Screen Sync")),
    )

    private suspend fun AboutViewModel.loaded(): AboutState = state.value.takeUnless { it.loading } ?: run {
        var result: AboutState? = null
        state.test {
            var item = awaitItem()
            while (item.loading) item = awaitItem()
            result = item
            cancelAndIgnoreRemainingEvents()
        }
        result!!
    }

    @Test
    fun `ER-05 the screen shows the number of logged errors`() = runTest {
        log.content.value = logged

        assertEquals(2, about().loaded().errorCount)
    }

    @Test
    fun `ER-05 the report shows the log with the phone and the address`() = runTest {
        log.content.value = logged
        val about = about()

        about.showReport()

        assertEquals(ErrorReport.text(logged, device, now, zone), about.report.value)
        about.hideReport()
        assertNull(about.report.value)
    }

    @Test
    fun `ER-06 deleting the log empties it`() = runTest {
        log.content.value = logged
        val about = about()

        about.deleteLog()

        assertEquals(1, log.cleared)
        assertEquals(0, about.loaded().errorCount)
    }

    @Test
    fun `AB-02 AB-03 and AB-04 the screen shows the version, the license and the libraries sorted by name`() = runTest {
        about().state.test {
            var state = awaitItem()
            while (state.loading) state = awaitItem()

            assertEquals("0.8.0", state.versionName)
            assertEquals("HiveDirector – Proprietary License", state.licenseText)
            assertEquals(listOf(activity, room, zxing), state.libraries)
        }
    }
}
