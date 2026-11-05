package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.ApplyResult
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateApplier
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** A colony in the summary; [name] is null for a colony without a name and a hive (LO-08). */
data class ScanColonyLine(val colonyId: UUID, val name: String?)

/** TP-23: what "Undo all" did. */
data class ScanUndone(val removed: Int, val kept: List<ScanColonyLine>)

/** TP-23: the colonies with a record, the notices of the scan, and what "Undo all" did. */
data class ScanTemplateSummary(
    val saved: List<ScanColonyLine>,
    val notices: List<ScanNotice>,
    val undone: ScanUndone? = null,
) {
    val canUndo: Boolean get() = undone == null && saved.isNotEmpty()
}

/** Fields that can show an error message. */
enum class ScanTemplateField { WITHDRAWAL_DAYS }

data class ScanTemplateState(
    val templates: List<Template> = emptyList(),
    val template: Template? = null,
    /** TP-22: starts empty and is never pre-filled (RM-11). */
    val withdrawalDays: String = "",
    val errors: Map<ScanTemplateField, ValidationError> = emptyMap(),
    /** The camera is on; before that the template is chosen and the withdrawal days are asked. */
    val scanning: Boolean = false,
    /** The colony that got the last record, shown as a message (TP-21). */
    val lastSaved: ScanColonyLine? = null,
    /** Counts every record made; each new value is confirmed with a short vibration. */
    val confirmations: Int = 0,
    val notice: ScanNotice? = null,
    val summary: ScanTemplateSummary? = null,
) {
    /** TP-22: a treatment template without withdrawal days asks for them once. */
    val needsWithdrawalDays: Boolean get() = (template?.content as? TemplateContent.Treatment)?.let { it.withdrawalDays == null } ?: false
}

/**
 * TP-21: scans hive after hive; every colony living in a scanned hive gets a record of the template at once. [templateId]
 * is null when the beekeeper still chooses the template.
 */
@HiltViewModel(assistedFactory = ScanTemplateViewModel.Factory::class)
class ScanTemplateViewModel @AssistedInject constructor(
    @Assisted private val templateId: UUID?,
    private val templates: TemplateRepository,
    private val hives: HiveRepository,
    private val colonies: ColonyRepository,
    private val applier: TemplateApplier,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(templateId: UUID?): ScanTemplateViewModel
    }

    private val _state = MutableStateFlow(ScanTemplateState())
    val state: StateFlow<ScanTemplateState> = _state.asStateFlow()

    /** The withdrawal days entered once for the whole batch (TP-22). */
    private var days: Int? = null

    /** The last code handled; the camera keeps seeing it, so it is taken once until another code comes (TP-21). */
    private var lastCode: String? = null

    /** The records of this batch, for the summary and "Undo all" (TP-23). */
    private val recorded = mutableListOf<AppliedRecord>()
    private val notices = mutableListOf<ScanNotice>()

    init {
        viewModelScope.launch {
            var initial = true
            templates.observeAll().collect { all ->
                _state.update { it.copy(templates = all) }
                if (initial && templateId != null) choose(templateId)
                initial = false
            }
        }
    }

    /** Chooses the template; scanning starts at once unless withdrawal days are asked first (TP-22). */
    fun choose(templateId: UUID) {
        val template = _state.value.templates.find { it.meta.id == templateId } ?: return
        _state.update { it.copy(template = template, errors = emptyMap(), withdrawalDays = "", scanning = false) }
        days = null
        if (!_state.value.needsWithdrawalDays) start()
    }

    fun setWithdrawalDays(text: String) = _state.update { it.copy(withdrawalDays = text, errors = emptyMap()) }

    /** Turns the camera on, after asking for missing withdrawal days (TP-22). */
    fun start() {
        val current = _state.value
        if (current.template == null) return
        if (current.needsWithdrawalDays) {
            val parsed = parseWholeNumber(current.withdrawalDays)
            if (parsed is Validated.Invalid) return fail(ValidationError.NUMBER_INVALID_FORMAT)
            days = (parsed as Validated.Valid).value ?: return fail(ValidationError.WITHDRAWAL_DAYS_MISSING)
        }
        _state.update { it.copy(scanning = true, errors = emptyMap()) }
    }

    /** TP-21: the record of the template for the colony in the scanned hive, or a notice. */
    fun onCode(text: String) {
        val current = _state.value
        val template = current.template ?: return
        if (!current.scanning || current.notice != null || current.summary != null || text == lastCode) return
        lastCode = text
        viewModelScope.launch {
            val code = QrCode.parse(text) as? QrCode.Valid ?: return@launch notice(ScanNotice.NotHiveDirectorCode)
            val hive = hives.observeAll().first().find { it.meta.id == code.hiveId }
                ?: return@launch notice(if (hives.isDeleted(code.hiveId)) ScanNotice.DeletedHive else ScanNotice.UnknownLabel)
            val colonyId = colonies.observeOpenPlacements().first().singleOrNull { it.hiveId == hive.meta.id }?.colonyId
                ?: return@launch notice(ScanNotice.HiveWithoutColony)
            val names = colonies.observeDisplayNames().first()
            if (recorded.any { it.colonyId == colonyId }) return@launch notice(ScanNotice.AlreadyRecorded(names[colonyId]))
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            val result = applier.apply(template, listOf(colonyId), today, settings.myPerson.first(), days)
            val record = (result as? ApplyResult.Done)?.saved?.singleOrNull() ?: return@launch notice(ScanNotice.HiveWithoutColony)
            recorded += record
            log.step(Steps.scanned("TemplateRecord"))
            _state.update { it.copy(lastSaved = ScanColonyLine(colonyId, names[colonyId]), confirmations = it.confirmations + 1) }
        }
    }

    fun dismiss() = _state.update { it.copy(notice = null) }

    /** TP-23: ends the batch and shows the summary. */
    fun finish() {
        viewModelScope.launch {
            val names = colonies.observeDisplayNames().first()
            _state.update {
                it.copy(
                    scanning = false,
                    summary = ScanTemplateSummary(recorded.map { record -> ScanColonyLine(record.colonyId, names[record.colonyId]) }, notices.toList()),
                )
            }
        }
    }

    /** TP-23: deletes the records of this batch, except the ones changed since. */
    fun undoAll() {
        viewModelScope.launch {
            val undone = applier.undo(recorded.toList())
            val names = colonies.observeDisplayNames().first()
            _state.update {
                it.copy(
                    summary = it.summary?.copy(
                        undone = ScanUndone(undone.removed.size, undone.kept.map { record -> ScanColonyLine(record.colonyId, names[record.colonyId]) }),
                    ),
                )
            }
        }
    }

    private fun notice(notice: ScanNotice) {
        notices += notice
        _state.update { it.copy(notice = notice) }
    }

    private fun fail(error: ValidationError) = _state.update { it.copy(errors = mapOf(ScanTemplateField.WITHDRAWAL_DAYS to error)) }
}
