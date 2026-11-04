package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.AdvanceLabelsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID

/** What one label shows: the QR code content and the name below it (QR-13). */
data class LabelContent(val code: String, val title: String)

/** Prefix and range of the labels printed in advance, as typed (QR-19). */
data class AdvanceForm(val prefix: String, val from: String, val to: String)

data class LabelExportState(
    val loading: Boolean = true,
    val page: LabelPage = LabelPage.DEFAULT,
    /** Exactly what the PDF will show, in order. */
    val labels: List<LabelContent> = emptyList(),
    /** Null for labels of existing hives; the form for labels in advance. */
    val advance: AdvanceForm? = null,
    /** Numbers left out because a live hive has them (QR-19). */
    val skipped: List<String> = emptyList(),
    val error: ValidationError? = null,
    /** The pages of the preview with their QR codes; empty while [building] (QR-35). */
    val preview: List<List<PlacedLabel>> = emptyList(),
    /** The preview of [labels] is being prepared; sharing and saving wait for it (QR-35). */
    val building: Boolean = false,
    /** The PDF is being written (QR-36). */
    val exporting: Boolean = false,
) {
    val pages: Int get() = if (labels.isEmpty()) 0 else (labels.size + page.labelsPerPage - 1) / page.labelsPerPage
}

/**
 * The labels to print: for the hives [hiveIds] (QR-10, QR-13), or in advance for new numbers when [hiveIds] is
 * null (QR-19, ADR 0024). Labels in advance get new UUIDs whenever the range changes; nothing is stored.
 * The preview is prepared off the main thread, for labels in advance once the typing pauses (QR-35, ADR 0045).
 */
@HiltViewModel(assistedFactory = LabelExportViewModel.Factory::class)
class LabelExportViewModel @AssistedInject constructor(
    @Assisted private val hiveIds: List<UUID>?,
    private val hives: HiveRepository,
    private val settings: SettingsRepository,
    private val ids: IdGenerator,
    private val writer: LabelPdfWriter,
    private val log: ErrorLog,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(hiveIds: List<UUID>?): LabelExportViewModel
    }

    private val _state = MutableStateFlow(LabelExportState())
    val state: StateFlow<LabelExportState> = _state.asStateFlow()

    private var existing: List<Hive> = emptyList()
    private var previewJob: Job? = null

    init {
        viewModelScope.launch {
            val page = settings.labelPage.first()
            existing = hives.observeAll().first()
            if (hiveIds == null) {
                _state.update { it.copy(loading = false, page = page) }
                showAdvance(AdvanceForm(prefix = DEFAULT_PREFIX, from = "1", to = page.labelsPerPage.toString()), pause = false)
            } else {
                val byId = existing.associateBy { it.meta.id }
                val labels = hiveIds.mapNotNull(byId::get).map { LabelContent(QrCode.encode(it), it.displayName) }
                _state.update { it.copy(loading = false, page = page, labels = labels) }
                buildPreview(pause = false)
            }
        }
    }

    /**
     * Runs [write], which shares or saves the PDF, while the state says so (QR-36). Returns null when an export is
     * running already. A success leaves a step (ER-08), a failure is logged and shown by the screen (ER-03).
     */
    suspend fun <T> export(saved: Boolean, write: suspend () -> T): Result<T>? {
        if (_state.value.exporting) return null
        _state.update { it.copy(exporting = true) }
        try {
            return runCatching { write() }
                .onSuccess { log.step(if (saved) Steps.LABELS_SAVED else Steps.LABELS_SHARED) }
                .onFailure {
                    if (it is CancellationException) throw it
                    log.error(ErrorArea.LABELS, it)
                }
        } finally {
            _state.update { it.copy(exporting = false) }
        }
    }

    /** QR-10, QR-16: writes exactly the labels of the preview. */
    fun writePdf(out: OutputStream) {
        val current = _state.value
        writer.write(current.page, current.labels, out)
    }

    /** QR-19: new numbers and new UUIDs for every change of prefix or range; the preview follows the pause (QR-35). */
    fun updateAdvance(form: AdvanceForm) = showAdvance(form, pause = true)

    private fun showAdvance(form: AdvanceForm, pause: Boolean) {
        val from = parseWholeNumber(form.from)
        val to = parseWholeNumber(form.to)
        if (from is Validated.Invalid || to is Validated.Invalid) {
            _state.update { it.copy(advance = form, labels = emptyList(), skipped = emptyList(), error = ValidationError.NUMBER_INVALID_FORMAT) }
            buildPreview(pause)
            return
        }
        val input = AdvanceLabelsInput(form.prefix, (from as Validated.Valid).value, (to as Validated.Valid).value)
        when (val result = input.toLabels(existing.map { it.number.value }.toSet())) {
            is Validated.Invalid ->
                _state.update { it.copy(advance = form, labels = emptyList(), skipped = emptyList(), error = result.errors.first()) }
            is Validated.Valid -> {
                val labels = result.value.numbers.map { number -> LabelContent(QrCode.encode(number, ids.newId()), number.value) }
                _state.update { it.copy(advance = form, labels = labels, skipped = result.value.skipped.map { s -> s.value }, error = null) }
            }
        }
        buildPreview(pause)
    }

    /** QR-35: prepares the pages of the current labels off the main thread; a newer call drops an older one. */
    private fun buildPreview(pause: Boolean) {
        previewJob?.cancel()
        val current = _state.value
        _state.update { it.copy(preview = emptyList(), building = current.labels.isNotEmpty()) }
        if (current.labels.isEmpty()) return
        previewJob = viewModelScope.launch {
            if (pause) delay(TYPING_PAUSE_MS)
            val pages = withContext(computation) { PlacedLabel.pages(current.page, current.labels) }
            _state.update { it.copy(preview = pages, building = false) }
        }
    }

    private companion object {
        const val DEFAULT_PREFIX = "V-"
        const val TYPING_PAUSE_MS = 500L
    }
}
