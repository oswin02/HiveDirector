package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.AdvanceLabelsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.util.UUID

/**
 * The labels to print for containers: for the containers [containerIds] (QR-43), or in advance for new names when
 * [containerIds] is null (QR-44). Labels in advance get new UUIDs whenever the range changes; nothing is stored. The
 * sheet, the preview and the PDF are those of the hive labels ([LabelSheet]).
 */
@HiltViewModel(assistedFactory = ContainerLabelsViewModel.Factory::class)
class ContainerLabelsViewModel @AssistedInject constructor(
    @Assisted private val containerIds: List<UUID>?,
    private val containers: HarvestContainerRepository,
    private val settings: SettingsRepository,
    private val ids: IdGenerator,
    writer: LabelPdfWriter,
    log: ErrorLog,
    @ComputationDispatcher computation: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(containerIds: List<UUID>?): ContainerLabelsViewModel
    }

    private val sheet = LabelSheet(viewModelScope, writer, log, computation)
    private val _state = sheet.state
    val state: StateFlow<LabelExportState> = _state.asStateFlow()

    private var existing: List<String> = emptyList()
    private var appLine = true

    /** QR-49: a link or the short code for the app only. */
    private var codes = LabelCodes.ANY_CAMERA

    init {
        viewModelScope.launch {
            val page = settings.labelPage.first()
            codes = settings.labelCodes.first()
            val live = containers.observeAll().first()
            existing = live.map { it.name }
            appLine = settings.labelAppLine.first()
            if (containerIds == null) {
                _state.update { it.copy(loading = false, page = page) }
                showAdvance(AdvanceForm(prefix = DEFAULT_PREFIX, from = "1", to = page.labelsPerPage.toString()), pause = false)
            } else {
                val byId = live.associateBy { it.meta.id }
                val labels = containerIds.mapNotNull(byId::get).map { container ->
                    LabelContent(QrCode.encodeContainer(container.name, container.meta.id, codes), container.name, colour = LabelColours.CONTAINER, appLine = appLine)
                }
                _state.update { it.copy(loading = false, page = page, labels = labels) }
                sheet.buildPreview(pause = false)
            }
        }
    }

    suspend fun <T> export(saved: Boolean, write: suspend () -> T): Result<T>? = sheet.export(saved, write)

    /** QR-10, QR-16: writes exactly the labels of the preview. */
    fun writePdf(out: OutputStream) = sheet.writePdf(out)

    /** QR-44: new names and new UUIDs for every change of prefix or range; the preview follows the pause (QR-35). */
    fun updateAdvance(form: AdvanceForm) = showAdvance(form, pause = true)

    private fun showAdvance(form: AdvanceForm, pause: Boolean) {
        val from = parseWholeNumber(form.from)
        val to = parseWholeNumber(form.to)
        if (from is Validated.Invalid || to is Validated.Invalid) {
            _state.update { it.copy(advance = form, labels = emptyList(), skipped = emptyList(), error = ValidationError.NUMBER_INVALID_FORMAT) }
        } else {
            val input = AdvanceLabelsInput(form.prefix, (from as Validated.Valid).value, (to as Validated.Valid).value)
            when (val result = input.toLabels(existing.toSet())) {
                is Validated.Invalid -> _state.update { it.copy(advance = form, labels = emptyList(), skipped = emptyList(), error = result.errors.first()) }
                is Validated.Valid -> {
                    val labels = result.value.numbers.map { name ->
                        LabelContent(QrCode.encodeContainer(name.value, ids.newId(), codes), name.value, colour = LabelColours.CONTAINER, appLine = appLine)
                    }
                    _state.update { it.copy(advance = form, labels = labels, skipped = result.value.skipped.map { s -> s.value }, error = null) }
                }
            }
        }
        sheet.buildPreview(pause)
    }

    private companion object {
        const val DEFAULT_PREFIX = "Eimer-"
    }
}
