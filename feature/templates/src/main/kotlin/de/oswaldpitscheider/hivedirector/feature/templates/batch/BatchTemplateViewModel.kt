package de.oswaldpitscheider.hivedirector.feature.templates.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.ApplyResult
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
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

/** A colony in a summary; [name] is null for a colony without a name and a hive (LO-08). */
data class ColonyLine(val colonyId: UUID, val name: String?)

/** TP-23: what "Undo all" did. */
data class UndoneLines(val removed: Int, val kept: List<ColonyLine>)

/** TP-23: the colonies with a record, those without, and what "Undo all" did. */
data class BatchSummary(
    val saved: List<ColonyLine>,
    val notSaved: List<ColonyLine>,
    val undone: UndoneLines? = null,
) {
    val canUndo: Boolean get() = undone == null && saved.isNotEmpty()
}

/** Fields that can show an error message. */
enum class BatchField { WITHDRAWAL_DAYS }

data class BatchTemplateState(
    val count: Int,
    val templates: List<Template> = emptyList(),
    val selected: UUID? = null,
    /** TP-22: starts empty and is never pre-filled (RM-11). */
    val withdrawalDays: String = "",
    val errors: Map<BatchField, ValidationError> = emptyMap(),
    val summary: BatchSummary? = null,
    /** TR-09: the purchases to choose from, newest first. */
    val purchases: List<MedicinePurchase> = emptyList(),
    /** TR-09: the purchase of the medicine, used only for a treatment template. */
    val purchaseId: UUID? = null,
) {
    /** TR-09: the purchase is offered for a treatment template, while there are purchases. */
    val offersPurchase: Boolean get() = template?.content is TemplateContent.Treatment && purchases.isNotEmpty()

    val template: Template? get() = templates.find { it.meta.id == selected }

    /** TP-22: a treatment template without withdrawal days asks for them once. */
    val needsWithdrawalDays: Boolean get() = (template?.content as? TemplateContent.Treatment)?.let { it.withdrawalDays == null } ?: false
}

/** TP-20: one record of a chosen template for each of [colonyIds]; TP-23: the summary with "Undo all". */
@HiltViewModel(assistedFactory = BatchTemplateViewModel.Factory::class)
class BatchTemplateViewModel @AssistedInject constructor(
    @Assisted private val colonyIds: List<UUID>,
    templates: TemplateRepository,
    private val colonies: ColonyRepository,
    private val applier: TemplateApplier,
    private val selection: ColonySelection,
    private val settings: SettingsRepository,
    purchases: MedicinePurchaseRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyIds: List<UUID>): BatchTemplateViewModel
    }

    private val _state = MutableStateFlow(BatchTemplateState(count = colonyIds.size))
    val state: StateFlow<BatchTemplateState> = _state.asStateFlow()

    /** The records of this batch, for "Undo all" (TP-23). */
    private var applied: List<AppliedRecord> = emptyList()

    init {
        viewModelScope.launch { templates.observeAll().collect { all -> _state.update { it.copy(templates = all) } } }
        viewModelScope.launch { purchases.observeAll().collect { all -> _state.update { it.copy(purchases = all) } } }
    }

    /** TR-09: names the purchase of the medicine for all treatments of the batch. */
    fun choosePurchase(purchaseId: UUID?) = _state.update { it.copy(purchaseId = purchaseId) }

    fun choose(templateId: UUID) = _state.update { it.copy(selected = templateId, errors = emptyMap()) }

    fun setWithdrawalDays(text: String) = _state.update { it.copy(withdrawalDays = text, errors = emptyMap()) }

    /** TP-20: one record per colony; TP-22: the withdrawal days first, if the template has none. */
    fun apply() {
        val current = _state.value
        val template = current.template ?: return
        var days: Int? = null
        if (current.needsWithdrawalDays) {
            val parsed = parseWholeNumber(current.withdrawalDays)
            if (parsed is Validated.Invalid) return fail(ValidationError.NUMBER_INVALID_FORMAT)
            days = (parsed as Validated.Valid).value ?: return fail(ValidationError.WITHDRAWAL_DAYS_MISSING)
        }
        viewModelScope.launch {
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            val result = applier.apply(template, colonyIds, today, settings.myPerson.first(), days, current.purchaseId.takeIf { current.offersPurchase })
            if (result !is ApplyResult.Done) return@launch fail(ValidationError.WITHDRAWAL_DAYS_MISSING)
            val names = colonies.observeDisplayNames().first()
            applied = result.saved
            selection.clear()
            _state.update {
                it.copy(
                    errors = emptyMap(),
                    summary = BatchSummary(
                        saved = result.saved.map { record -> ColonyLine(record.colonyId, names[record.colonyId]) },
                        notSaved = result.notSaved.map { id -> ColonyLine(id, names[id]) },
                    ),
                )
            }
        }
    }

    /** TP-23: deletes the records of this batch, except the ones changed since. */
    fun undoAll() {
        viewModelScope.launch {
            val undone = applier.undo(applied)
            val names = colonies.observeDisplayNames().first()
            _state.update {
                it.copy(
                    summary = it.summary?.copy(
                        undone = UndoneLines(undone.removed.size, undone.kept.map { record -> ColonyLine(record.colonyId, names[record.colonyId]) }),
                    ),
                )
            }
        }
    }

    private fun fail(error: ValidationError) = _state.update { it.copy(errors = mapOf(BatchField.WITHDRAWAL_DAYS to error)) }
}
