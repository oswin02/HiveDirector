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
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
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
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockController
import de.oswaldpitscheider.hivedirector.core.model.validation.parseMilli
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
) {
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
    adder: AttachmentAdder,
    attachments: AttachmentRepository,
    files: AttachmentFiles,
    sync: SyncService,
    captured: CapturedPhotos,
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

    /** HQ-06: the lab reports of the analysis, up to three; kept as pending while the analysis is new. */
    val reports = AttachmentBlockController(
        AttachmentKind.LAB_REPORT, Attachment.MAX_REPORTS_PER_ANALYSIS, viewModelScope, adder, files, sync, captured,
    ) { attachments.observeReports(it) }.also { controller -> id?.let(controller::owner) }

    private var closeAfterHint = false

    init {
        viewModelScope.launch { harvest.observeBatch(batchId).collect { batch -> _state.update { it.copy(batch = batch) } } }
        if (id != null) {
            viewModelScope.launch {
                val analysis = analyses.observeOfBatch(batchId).first().find { it.meta.id == id }
                _state.update { if (analysis == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = analysis.toForm()) }
            }
        }
    }

    fun update(form: AnalysisForm) = _state.update { it.copy(form = form, errors = AnalysisErrors()) }

    /** AT-07: the hint was read; an analysis saved with its first lab reports closes now. */
    fun dismissHint() {
        reports.dismissHint()
        _state.update { it.copy(closed = closeAfterHint || it.closed) }
    }

    fun save() {
        val form = _state.value.form
        val input = HarvestAnalysisInput(batchId, form.date, form.lab, form.values, form.notes)
        viewModelScope.launch {
            val result = if (id == null) analyses.create(input) else analyses.update(id, input)
            if (result is WriteResult.Saved && id == null) {
                // HQ-06: the lab reports kept for a new analysis are attached now that it exists.
                reports.attachPending(result.value.meta.id)
            }
            closeAfterHint = reports.state.value.noSyncHint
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
