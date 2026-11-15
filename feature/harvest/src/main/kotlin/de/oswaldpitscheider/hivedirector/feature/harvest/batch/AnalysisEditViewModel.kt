package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyLimits
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestAnalysisInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseMilli
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed (HQ-03): each value in its own unit, comma or point. */
data class AnalysisForm(
    val date: LocalDate,
    val lab: String = "",
    val values: Map<HoneyValue, String> = emptyMap(),
    val notes: String = "",
)

/** What is wrong with the form, by field. */
data class AnalysisErrors(
    val date: ValidationError? = null,
    /** HQ-03: no value at all. */
    val analysis: ValidationError? = null,
    val values: Map<HoneyValue, ValidationError> = emptyMap(),
) {
    val any: Boolean get() = date != null || analysis != null || values.isNotEmpty()
}

/** A saved lab report with the state of its file (AT-05, AT-06). */
data class ReportItem(val attachment: Attachment, val file: AttachmentFileState)

/** HQ-06, AT-03: why the last lab report was not added. */
enum class ReportMessage { LIMIT_REACHED, NOT_USABLE, PDF_TOO_LARGE }

data class AnalysisEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: AnalysisForm,
    val batch: HarvestBatch? = null,
    val loading: Boolean = false,
    val errors: AnalysisErrors = AnalysisErrors(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the analysis no longer exists. */
    val closed: Boolean = false,
    /** HQ-06: the lab reports of a saved analysis, in the order they were added. */
    val reports: List<ReportItem> = emptyList(),
    /** HQ-06: addresses of the lab reports of a new analysis, attached when it is saved. */
    val pending: List<String> = emptyList(),
    val message: ReportMessage? = null,
    /** AT-07 */
    val noSyncHint: Boolean = false,
    /** AT-08: the lab report that waits for the confirmation of its removal. */
    val removingReport: UUID? = null,
) {
    val reportCount: Int get() = reports.size + pending.size

    /** HQ-04: each typed value against the limit of the batch's class and mark; values that are blank or no number have none. */
    val verdicts: Map<HoneyValue, Verdict>
        get() {
            val batch = batch ?: return emptyMap()
            return form.values.mapNotNull { (value, text) ->
                val milli = (parseMilli(text) as? Validated.Valid)?.value ?: return@mapNotNull null
                value to HoneyLimits.verdict(value, milli, batch.qualityClass, batch.qualityMark)
            }.toMap()
        }
}

/** Records a new analysis of the batch [batchId] when [id] is null, otherwise edits it (HQ-03, HQ-04, HQ-06). */
@HiltViewModel(assistedFactory = AnalysisEditViewModel.Factory::class)
class AnalysisEditViewModel @AssistedInject constructor(
    @Assisted("batchId") private val batchId: UUID,
    @Assisted("id") private val id: UUID?,
    harvest: HarvestRepository,
    private val analyses: HarvestAnalysisRepository,
    private val adder: AttachmentAdder,
    attachments: AttachmentRepository,
    private val files: AttachmentFiles,
    sync: SyncService,
    private val captured: CapturedPhotos,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("batchId") batchId: UUID, @Assisted("id") id: UUID?): AnalysisEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(AnalysisEditState(isNew = id == null, today = today, form = AnalysisForm(date = today), loading = id != null))
    val state: StateFlow<AnalysisEditState> = _state.asStateFlow()

    private var closeAfterHint = false

    init {
        // HQ-06: photos taken with the camera in the app arrive while this form stays open behind the camera.
        captured.clear()
        viewModelScope.launch {
            captured.photos.collect { if (it.isNotEmpty()) addReports(captured.take()) }
        }
        viewModelScope.launch { harvest.observeBatch(batchId).collect { batch -> _state.update { it.copy(batch = batch) } } }
        if (id != null) {
            viewModelScope.launch {
                val analysis = analyses.observeOfBatch(batchId).first().find { it.meta.id == id }
                _state.update { if (analysis == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = analysis.toForm()) }
            }
            viewModelScope.launch {
                combine(attachments.observeReports(id), sync.status) { list, _ -> list }.collect { list ->
                    val present = files.keys()
                    val damaged = files.damagedKeys()
                    val items = list.map { report ->
                        ReportItem(report, if (report.fileKey in present) AttachmentFileState.LOADED else if (report.fileKey in damaged) AttachmentFileState.DAMAGED else AttachmentFileState.LOADING)
                    }
                    _state.update { it.copy(reports = items) }
                }
            }
        }
    }

    fun update(form: AnalysisForm) = _state.update { it.copy(form = form, errors = AnalysisErrors()) }

    /** HQ-06: adds lab reports to a saved analysis, or keeps them until a new one is saved. */
    fun addReports(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            if (id == null) {
                val room = (Attachment.MAX_REPORTS_PER_ANALYSIS - _state.value.reportCount).coerceAtLeast(0)
                _state.update {
                    it.copy(pending = it.pending + uris.take(room), message = if (uris.size > room) ReportMessage.LIMIT_REACHED else it.message)
                }
            } else {
                uris.forEach { uri -> if (!attach(id, uri)) return@launch }
            }
        }
    }

    /** Adds one lab report; false when the rest should not be tried (limit, analysis gone). */
    private suspend fun attach(analysisId: UUID, uri: String): Boolean =
        when (val result = adder.add(AttachmentKind.LAB_REPORT, analysisId, uri)) {
            is AddResult.Added -> {
                if (result.noSyncHint) _state.update { it.copy(noSyncHint = true) }
                true
            }
            is AddResult.NotImported -> {
                val message = if (result.error == ImportError.PDF_TOO_LARGE) ReportMessage.PDF_TOO_LARGE else ReportMessage.NOT_USABLE
                _state.update { it.copy(message = message) }
                true
            }
            is AddResult.Rejected -> {
                _state.update { it.copy(message = ReportMessage.LIMIT_REACHED) }
                false
            }
            AddResult.OwnerNotFound -> false
        }

    fun removePending(uri: String) = _state.update { it.copy(pending = it.pending - uri) }

    fun messageShown() = _state.update { it.copy(message = null) }

    /** AT-07: the hint was read; an analysis saved with its first lab reports closes now. */
    fun dismissHint() = _state.update { it.copy(noSyncHint = false, closed = closeAfterHint || it.closed) }

    /** AT-08: asks before a lab report is removed. */
    fun requestRemoveReport(reportId: UUID) = _state.update { it.copy(removingReport = reportId) }

    fun dismissRemoveReport() = _state.update { it.copy(removingReport = null) }

    fun confirmRemoveReport() {
        val reportId = _state.value.removingReport ?: return
        viewModelScope.launch {
            adder.remove(reportId)
            _state.update { it.copy(removingReport = null) }
        }
    }

    /** The content of a lab report's file, for its thumbnail and the full-screen view. */
    suspend fun reportBytes(fileKey: String): ByteArray? = files.read(fileKey)

    fun save() {
        val form = _state.value.form
        val input = HarvestAnalysisInput(batchId, form.date, form.lab, form.values, form.notes)
        viewModelScope.launch {
            val result = if (id == null) analyses.create(input) else analyses.update(id, input)
            if (result is WriteResult.Saved && id == null) {
                // HQ-06: the lab reports kept for a new analysis are attached now that it exists.
                for (uri in _state.value.pending) if (!attach(result.value.meta.id, uri)) break
                _state.update { it.copy(pending = emptyList()) }
            }
            closeAfterHint = _state.value.noSyncHint
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toErrors(form))
                    is WriteResult.Saved -> it.copy(errors = AnalysisErrors(), closed = !closeAfterHint)
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            analyses.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun HarvestAnalysis.toForm() = AnalysisForm(
    date = date,
    lab = lab.orEmpty(),
    values = values().mapValues { (_, milli) -> BigDecimal(milli).movePointLeft(3).stripTrailingZeros().toPlainString() },
    notes = notes.orEmpty(),
)

/** The fields behind the errors: a value that is not a number is found by parsing it again. */
private fun Set<ValidationError>.toErrors(form: AnalysisForm): AnalysisErrors = AnalysisErrors(
    date = firstOrNull { it == ValidationError.DATE_IN_FUTURE },
    analysis = firstOrNull { it == ValidationError.ANALYSIS_EMPTY },
    values = form.values.mapNotNull { (value, text) -> (parseMilli(text) as? Validated.Invalid)?.let { value to it.errors.first() } }.toMap(),
)
