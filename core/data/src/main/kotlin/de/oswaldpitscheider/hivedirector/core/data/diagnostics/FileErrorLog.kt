package de.oswaldpitscheider.hivedirector.core.data.diagnostics

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorEntries
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogCodec
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogContent
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Redaction
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.TrailEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executor

/**
 * The error log as one JSON file (ADR 0030). The file lies in the app's no-backup folder, so it is neither synced
 * nor in Android's backup (ER-04). The log is read on first use; changes are written by [writer] in the background,
 * a crash at once, because the app ends right after it (ER-03). Reporting never throws: it runs inside error handling.
 */
class FileErrorLog(
    private val file: File,
    private val clock: Clock,
    private val appVersion: String,
    private val writer: Executor,
) : ErrorLog {
    private val lock = Any()
    private val fileLock = Any()
    private var state: MutableStateFlow<ErrorLogContent>? = null

    override val content: Flow<ErrorLogContent> = flow { emitAll(state()) }.flowOn(Dispatchers.IO)

    override fun error(area: ErrorArea, error: Throwable) = change(now = area == ErrorArea.CRASH) {
        it.withError(ErrorEntries.of(area, error, clock.now(), appVersion), clock.now())
    }

    override fun problem(area: ErrorArea, description: String) = change(now = false) {
        it.withError(ErrorEntries.problem(area, description, clock.now(), appVersion), clock.now())
    }

    override fun step(action: String) = change(now = false) { it.withStep(TrailEntry(clock.now(), Redaction.redact(action))) }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        synchronized(lock) { state().value = ErrorLogContent.EMPTY }
        save()
    }

    private fun change(now: Boolean, update: (ErrorLogContent) -> ErrorLogContent) {
        try {
            synchronized(lock) { state().value = update(state().value) }
            if (now) save() else writer.execute(::save)
        } catch (_: Exception) {
            // Losing a log entry is better than failing inside error handling.
        }
    }

    /** Writes the latest state; a write that runs late writes the newer state, never an older one. */
    private fun save() {
        try {
            synchronized(fileLock) {
                val text = synchronized(lock) { ErrorLogCodec.encode(state().value) }
                file.parentFile?.mkdirs()
                val temp = File(file.path + ".tmp")
                temp.writeText(text)
                if (!temp.renameTo(file)) file.writeText(text)
            }
        } catch (_: Exception) {
            // See change().
        }
    }

    private fun state(): MutableStateFlow<ErrorLogContent> = synchronized(lock) {
        state ?: MutableStateFlow(load()).also { state = it }
    }

    private fun load(): ErrorLogContent {
        val text = try {
            file.takeIf { it.exists() }?.readText()
        } catch (_: Exception) {
            null
        }
        return text?.let(ErrorLogCodec::decode)?.pruned(clock.now()) ?: ErrorLogContent.EMPTY
    }
}
