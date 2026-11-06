package de.oswaldpitscheider.hivedirector.feature.labels

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream

/**
 * The part of the label screens that is the same for hives and containers: the state of the sheet, the preview prepared
 * off the main thread (QR-35, ADR 0045) and writing the PDF while the state says so (QR-10, QR-16, QR-36).
 */
internal class LabelSheet(
    private val scope: CoroutineScope,
    private val writer: LabelPdfWriter,
    private val log: ErrorLog,
    private val computation: CoroutineDispatcher,
) {
    val state = MutableStateFlow(LabelExportState())

    private var previewJob: Job? = null

    /**
     * Runs [write], which shares or saves the PDF, while the state says so (QR-36). Returns null when an export is
     * running already. A success leaves a step (ER-08), a failure is logged and shown by the screen (ER-03).
     */
    suspend fun <T> export(saved: Boolean, write: suspend () -> T): Result<T>? {
        if (state.value.exporting) return null
        state.update { it.copy(exporting = true) }
        try {
            return runCatching { write() }
                .onSuccess { log.step(if (saved) Steps.LABELS_SAVED else Steps.LABELS_SHARED) }
                .onFailure {
                    if (it is CancellationException) throw it
                    log.error(ErrorArea.LABELS, it)
                }
        } finally {
            state.update { it.copy(exporting = false) }
        }
    }

    /** QR-10, QR-16: writes exactly the labels of the preview. */
    fun writePdf(out: OutputStream) {
        val current = state.value
        writer.write(current.page, current.labels, out)
    }

    /** QR-35: prepares the pages of the current labels off the main thread; a newer call drops an older one. */
    fun buildPreview(pause: Boolean) {
        previewJob?.cancel()
        val current = state.value
        state.update { it.copy(preview = emptyList(), building = current.labels.isNotEmpty()) }
        if (current.labels.isEmpty()) return
        previewJob = scope.launch {
            if (pause) delay(TYPING_PAUSE_MS)
            val pages = withContext(computation) { PlacedLabel.pages(current.page, current.labels) }
            state.update { it.copy(preview = pages, building = false) }
        }
    }

    private companion object {
        const val TYPING_PAUSE_MS = 500L
    }
}
