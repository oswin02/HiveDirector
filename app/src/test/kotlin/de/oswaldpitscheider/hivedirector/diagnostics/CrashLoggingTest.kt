package de.oswaldpitscheider.hivedirector.diagnostics

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CrashLoggingTest {

    private val original: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()

    @AfterEach
    fun restore() = Thread.setDefaultUncaughtExceptionHandler(original)

    @Test
    fun `ER-03 a crash is logged, then Android ends the app as before`() {
        val handed = mutableListOf<Throwable>()
        Thread.setDefaultUncaughtExceptionHandler { _, error -> handed += error }
        val log = FakeErrorLog()
        val crash = IllegalStateException("boom")

        CrashLogging.install(log)
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), crash)

        assertEquals(listOf(ErrorArea.CRASH to crash), log.errors.toList())
        assertEquals(listOf<Throwable>(crash), handed)
    }
}
