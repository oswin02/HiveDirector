package de.oswaldpitscheider.hivedirector.diagnostics

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog

/** ER-03: a crash is written to the error log before Android ends the app as usual. */
object CrashLogging {
    fun install(log: ErrorLog) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // The log writes a crash at once and never throws.
            log.error(ErrorArea.CRASH, error)
            previous?.uncaughtException(thread, error)
        }
    }
}
