package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
) {
    val pages: Int get() = if (labels.isEmpty()) 0 else (labels.size + page.labelsPerPage - 1) / page.labelsPerPage
}

/**
 * The labels to print: for the hives [hiveIds] (QR-10, QR-13), or in advance for new numbers when [hiveIds] is
 * null (QR-19, ADR 0024). Labels in advance get new UUIDs whenever the range changes; nothing is stored.
 */
@HiltViewModel(assistedFactory = LabelExportViewModel.Factory::class)
class LabelExportViewModel @AssistedInject constructor(
    @Assisted private val hiveIds: List<UUID>?,
    private val hives: HiveRepository,
    private val settings: SettingsRepository,
    private val ids: IdGenerator,
    private val writer: LabelPdfWriter,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(hiveIds: List<UUID>?): LabelExportViewModel
    }

    private val _state = MutableStateFlow(LabelExportState())
    val state: StateFlow<LabelExportState> = _state.asStateFlow()

    private var existing: List<Hive> = emptyList()

    init {
        viewModelScope.launch {
            val page = settings.labelPage.first()
            existing = hives.observeAll().first()
            if (hiveIds == null) {
                _state.update { it.copy(loading = false, page = page) }
                updateAdvance(AdvanceForm(prefix = DEFAULT_PREFIX, from = "1", to = page.labelsPerPage.toString()))
            } else {
                val byId = existing.associateBy { it.meta.id }
                val labels = hiveIds.mapNotNull(byId::get).map { LabelContent(QrCode.encode(it), it.displayName) }
                _state.update { it.copy(loading = false, page = page, labels = labels) }
            }
        }
    }

    /** QR-10, QR-16: writes exactly the labels of the preview. */
    /** ER-08: the labels were handed to the share sheet or saved in a file. */
    fun exported(saved: Boolean) = log.step(if (saved) Steps.LABELS_SAVED else Steps.LABELS_SHARED)

    /** ER-03: sharing or saving failed; the screen shows a message. */
    fun exportFailed(error: Throwable) = log.error(ErrorArea.LABELS, error)

    fun writePdf(out: OutputStream) {
        val current = _state.value
        writer.write(current.page, current.labels, out)
    }

    /** QR-19: new numbers and new UUIDs for every change of prefix or range. */
    fun updateAdvance(form: AdvanceForm) {
        val from = parseWholeNumber(form.from)
        val to = parseWholeNumber(form.to)
        if (from is Validated.Invalid || to is Validated.Invalid) {
            _state.update { it.copy(advance = form, labels = emptyList(), skipped = emptyList(), error = ValidationError.NUMBER_INVALID_FORMAT) }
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
    }

    private companion object {
        const val DEFAULT_PREFIX = "V-"
    }
}
