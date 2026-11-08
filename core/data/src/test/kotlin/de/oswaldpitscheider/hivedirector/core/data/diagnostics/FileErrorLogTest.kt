package de.oswaldpitscheider.hivedirector.core.data.diagnostics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorEntry
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogCodec
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogContent
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.TrailEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.Executor

@RunWith(AndroidJUnit4::class)
class FileErrorLogTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.noBackupFilesDir, "test-error-log.json").apply { delete() }
    private var now = Instant.parse("2026-11-02T12:00:00Z")
    private val clock = Clock { now }

    /** Runs file writes at once, like a finished background write. */
    private val direct = Executor { it.run() }

    /** Never runs file writes, like a background write that has not happened yet. */
    private val held = mutableListOf<Runnable>()
    private val never = Executor { held += it }

    private fun log(writer: Executor = direct) = FileErrorLog(file, clock, "0.10.0", writer)

    private fun stored(): ErrorLogContent = ErrorLogCodec.decode(file.readText())

    @Test
    fun `ER-01 an error is kept in the file and read again by the next start of the app`() = runTest {
        log().error(ErrorArea.SYNC_FOLDER, IOException("read failed"))

        val errors = log().content.first().errors

        assertEquals(1, errors.size)
        assertEquals(ErrorArea.SYNC_FOLDER, errors.single().area)
        assertEquals("java.io.IOException", errors.single().kind)
        assertEquals("0.10.0", errors.single().appVersion)
        assertEquals(now, errors.single().at)
    }

    @Test
    fun `ER-03 a problem without an exception is kept`() = runTest {
        log().problem(ErrorArea.SYNC, "Sync file damaged: no JSON object")

        assertEquals("Sync file damaged: no JSON object", stored().errors.single().message)
    }

    @Test
    fun `ER-03 a crash is in the file before the call returns, other errors are written in the background`() {
        val log = log(never)

        log.error(ErrorArea.SYNC, IOException("later"))
        assertFalse(file.exists())

        log.error(ErrorArea.CRASH, IllegalStateException("boom"))
        assertEquals(listOf(ErrorArea.SYNC, ErrorArea.CRASH), stored().errors.map { it.area })
    }

    @Test
    fun `ER-04 errors older than 30 days are gone when the app starts`() = runTest {
        file.writeText(
            ErrorLogCodec.encode(
                ErrorLogContent(errors = listOf(entry(now.minus(Duration.ofDays(31))), entry(now.minus(Duration.ofDays(1))))),
            ),
        )

        assertEquals(listOf(now.minus(Duration.ofDays(1))), log().content.first().errors.map { it.at })
    }

    @Test
    fun `ER-04 an unreadable file gives an empty log, which the next error replaces`() = runTest {
        file.writeText("{ broken")
        val log = log()

        assertEquals(ErrorLogContent.EMPTY, log.content.first())
        log.error(ErrorArea.LABELS, IOException("x"))
        assertEquals(1, stored().errors.size)
    }

    @Test
    fun `ER-04 the log lies in the folder that Android's backup leaves out`() {
        assertEquals(context.noBackupFilesDir, DiagnosticsModule.errorLogFile(context).parentFile)
    }

    @Test
    fun `ER-06 deleting the log removes the errors and the trail`() = runTest {
        val log = log()
        log.error(ErrorArea.SYNC, IOException("x"))
        log.step("Sync started")

        log.clear()

        assertEquals(ErrorLogContent.EMPTY, log.content.first())
        assertEquals(ErrorLogContent.EMPTY, stored())
    }

    @Test
    fun `ER-08 steps are kept with their time`() = runTest {
        val log = log()
        log.step("Screen ColonyList")
        now = now.plusSeconds(5)
        log.step("Sync started")

        assertEquals(
            listOf(TrailEntry(Instant.parse("2026-11-02T12:00:00Z"), "Screen ColonyList"), TrailEntry(now, "Sync started")),
            stored().trail,
        )
    }

    @Test
    fun `reporting never throws, even when the file cannot be written`() = runTest {
        val blocked = File(File(context.noBackupFilesDir, "not-a-folder").apply { delete(); writeText("x") }, "log.json")
        val log = FileErrorLog(blocked, clock, "0.10.0", direct)

        // Reaching the end without an exception is the point; the entries stay in memory for this session's report.
        log.error(ErrorArea.CRASH, IllegalStateException("boom"))
        log.step("Sync started")

        assertFalse(blocked.exists())
        val content = log.content.first()
        assertEquals(listOf(ErrorArea.CRASH), content.errors.map { it.area })
        assertEquals("Sync started", content.trail.last().action)
    }

    private fun entry(at: Instant) = ErrorEntry(at, "0.9.0", ErrorArea.SYNC, "java.io.IOException", null, "")
}
