package de.oswaldpitscheider.hivedirector.feature.labels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelGroups
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelSizes
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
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
 * What one label shows (QR-13, QR-28): the code, the display name, the number when it differs from the name (then the
 * number stands on top and the name below it), the type when the type line is on (QR-30), the frame colour as
 * 0xRRGGBB (QR-37) and whether the app line is on (QR-29).
 */
data class LabelContent(
    val code: String,
    val title: String,
    val number: String? = null,
    val type: HiveTypeLabel? = null,
    val colour: Int = LabelColours.HONEY,
    val appLine: Boolean = true,
    /** HT-13, HV-29: the label size of the type; null uses the label page of the settings (QR-52). */
    val size: LabelSize? = null,
)

/** Prefix and range of the labels printed in advance, as typed (QR-19). */
data class AdvanceForm(
    val prefix: String,
    val from: String,
    val to: String,
    val type: HiveTypeChoice = HiveTypeChoice.None,
    /** QR-53: the container type of labels of containers in advance; null for none. */
    val containerTypeId: UUID? = null,
)

data class LabelExportState(
    val loading: Boolean = true,
    val page: LabelPage = LabelPage.DEFAULT,
    /** Exactly what the PDF will show, in order. */
    val labels: List<LabelContent> = emptyList(),
    /** Null for labels of existing hives; the form for labels in advance. */
    val advance: AdvanceForm? = null,
    /** QR-38: the types to pick for labels in advance. */
    val typeChoices: List<HiveTypeChoice> = emptyList(),
    /** QR-53: the container types to pick for labels of containers in advance, id and name. */
    val containerTypeChoices: List<Pair<UUID, String>> = emptyList(),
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
    /** QR-52: every size starts on its own pages. */
    val pages: Int get() = LabelGroups.pageCount(page, labels.map { it.size })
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
    private val types: OwnHiveTypeRepository,
    private val typeSettings: HiveTypeSettingRepository,
    private val ids: IdGenerator,
    private val writer: LabelPdfWriter,
    private val log: ErrorLog,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(hiveIds: List<UUID>?): LabelExportViewModel
    }

    private val sheet = LabelSheet(viewModelScope, writer, log, computation)
    private val _state = sheet.state
    val state: StateFlow<LabelExportState> = _state.asStateFlow()

    private var existing: List<Hive> = emptyList()
    private var ownTypes: List<OwnHiveType> = emptyList()
    private var changedTypes: List<HiveTypeSetting> = emptyList()
    private var typeLine = false
    private var appLine = true

    /** QR-49: a link or the short code for the app only. */
    private var codes = LabelCodes.ANY_CAMERA

    init {
        viewModelScope.launch {
            val page = settings.labelPage.first()
            codes = settings.labelCodes.first()
            existing = hives.observeAll().first()
            ownTypes = types.observeAll().first()
            changedTypes = typeSettings.observeAll().first()
            typeLine = settings.labelTypeLine.first()
            appLine = settings.labelAppLine.first()
            if (hiveIds == null) {
                _state.update { it.copy(loading = false, page = page, typeChoices = HiveTypes.choices(ownTypes, changedTypes)) }
                showAdvance(AdvanceForm(prefix = DEFAULT_PREFIX, from = "1", to = page.labelsPerPage.toString()), pause = false)
            } else {
                val byId = existing.associateBy { it.meta.id }
                val names = ownTypes.associate { it.meta.id to it.name }
                val labels = hiveIds.mapNotNull(byId::get).map { hive ->
                    LabelContent(
                        code = QrCode.encode(hive, codes),
                        title = hive.displayName,
                        number = hive.number.value.takeIf { it != hive.displayName },
                        type = HiveTypes.label(hive, names, changedTypes).takeIf { typeLine },
                        colour = LabelColours.of(hive, ownTypes, changedTypes),
                        appLine = appLine,
                        size = LabelSizes.of(hive, ownTypes, changedTypes),
                    )
                }
                _state.update { it.copy(loading = false, page = page, labels = labels) }
                buildPreview(pause = false)
            }
        }
    }

    suspend fun <T> export(saved: Boolean, write: suspend () -> T): Result<T>? = sheet.export(saved, write)

    /** QR-10, QR-16: writes exactly the labels of the preview. */
    fun writePdf(out: OutputStream) = sheet.writePdf(out)

    /** QR-19: new numbers and new UUIDs for every change of prefix or range; the preview follows the pause (QR-35). */
    fun updateAdvance(form: AdvanceForm) {
        // QR-53: a newly picked type brings its prefix, unless the beekeeper typed a prefix of their own.
        val before = _state.value.advance
        val preset = if (before != null && form.type != before.type && form.prefix == prefixOf(before.type)) form.copy(prefix = prefixOf(form.type)) else form
        showAdvance(preset, pause = true)
    }

    /** HT-14: the prefix of a type for labels in advance; `V-` without a type. */
    private fun prefixOf(type: HiveTypeChoice): String = when (type) {
        is HiveTypeChoice.Predefined -> HiveTypePrefixes.of(type.type, changedTypes.firstOrNull { it.code == type.type })
        is HiveTypeChoice.Own -> ownTypes.firstOrNull { it.meta.id == type.id }?.let(HiveTypePrefixes::of) ?: DEFAULT_PREFIX
        HiveTypeChoice.None -> DEFAULT_PREFIX
    }

    /** HT-13: the label size of a type; null uses the label page of the settings. */
    private fun sizeOf(type: HiveTypeChoice): LabelSize? = when (type) {
        is HiveTypeChoice.Predefined -> changedTypes.firstOrNull { it.code == type.type }?.labelSize
        is HiveTypeChoice.Own -> ownTypes.firstOrNull { it.meta.id == type.id }?.labelSize
        HiveTypeChoice.None -> null
    }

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
                // QR-33, QR-38: the picked type goes into the code, the colour and, when switched on, the type line.
                val hint = when (val type = form.type) {
                    is HiveTypeChoice.Predefined -> QrCode.TypeHint.Predefined(type.type)
                    is HiveTypeChoice.Own -> QrCode.TypeHint.Own(type.id)
                    HiveTypeChoice.None -> null
                }
                val label = when (val type = form.type) {
                    is HiveTypeChoice.Predefined -> HiveTypeLabel.Predefined(type.type, type.name)
                    is HiveTypeChoice.Own -> HiveTypeLabel.Own(type.name)
                    HiveTypeChoice.None -> null
                }
                val colour = when (val type = form.type) {
                    is HiveTypeChoice.Predefined -> LabelColours.of(type.type, changedTypes.firstOrNull { it.code == type.type })
                    is HiveTypeChoice.Own -> ownTypes.firstOrNull { it.meta.id == type.id }?.colour?.rgb ?: LabelColours.HONEY
                    HiveTypeChoice.None -> LabelColours.HONEY
                }
                val size = sizeOf(form.type)
                val labels = result.value.numbers.map { number ->
                    LabelContent(QrCode.encode(number, ids.newId(), hint, codes), number.value, type = label.takeIf { typeLine }, colour = colour, appLine = appLine, size = size)
                }
                _state.update { it.copy(advance = form, labels = labels, skipped = result.value.skipped.map { s -> s.value }, error = null) }
            }
        }
        buildPreview(pause)
    }

    private fun buildPreview(pause: Boolean) = sheet.buildPreview(pause)

    private companion object {
        const val DEFAULT_PREFIX = "V-"
    }
}
