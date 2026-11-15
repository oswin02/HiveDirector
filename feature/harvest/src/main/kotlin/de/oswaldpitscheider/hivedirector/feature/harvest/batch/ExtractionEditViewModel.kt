package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyQuality
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.toInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWater
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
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

/** An open removal the extraction can take (HV-21, HV-22); [colonyName] is null for a deleted colony. */
data class AvailableRemoval(
    val id: UUID,
    val colonyName: String?,
    val date: LocalDate,
    val combs: Int?,
    val amount: Grams?,
    val amountEntered: Boolean,
    val honeyType: String?,
)

/** The form as typed or picked; [amountTyped] stops the amount following the chosen removals. */
data class ExtractionForm(
    val date: LocalDate,
    val personId: UUID? = null,
    val selected: Set<UUID> = emptySet(),
    val amountKg: String = "",
    val amountTyped: Boolean = false,
    /** HQ-17: the water content as typed, optional. */
    val water: String = "",
)

/** Fields that can show an error message. */
enum class ExtractionField { DATE, AMOUNT, WATER }

/** HV-23: the honey types of the removals that differ from the batch's; "keep" is always offered. */
data class TypeQuestion(val types: List<String>, val batchType: String?)

data class ExtractionEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: ExtractionForm,
    val loading: Boolean = false,
    val batchCode: String? = null,
    /** HQ-18: the batch whose class and mark decide the water limit. */
    val batch: HarvestBatch? = null,
    /** HV-22: the open removals, and those of this extraction, newest first. */
    val available: List<AvailableRemoval> = emptyList(),
    val people: List<Person> = emptyList(),
    val errors: Map<ExtractionField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val question: TypeQuestion? = null,
    val closed: Boolean = false,
) {
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)

    /** HQ-18: the typed water content against the water limit of the batch; null without a valid value. */
    val waterVerdict: Verdict? get() {
        val batch = batch ?: return null
        val milli = (parseWater(form.water) as? Validated.Valid)?.value ?: return null
        return HoneyQuality.waterVerdict(milli, batch)
    }

    /** The estimated sum of the chosen removals; null while none is chosen. */
    val estimate: Grams? get() = form.selected.takeIf { it.isNotEmpty() }?.let { ids ->
        Grams(available.filter { it.id in ids }.sumOf { it.amount?.value ?: 0 })
    }
}

/** Records a new extraction in the batch [batchId] when [id] is null, otherwise changes it (HV-22, HV-23, HV-25). */
@HiltViewModel(assistedFactory = ExtractionEditViewModel.Factory::class)
class ExtractionEditViewModel @AssistedInject constructor(
    @Assisted("batchId") private val batchId: UUID,
    @Assisted("id") private val id: UUID?,
    private val harvest: HarvestRepository,
    private val extractions: HarvestExtractionRepository,
    removals: HarvestRemovalRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("batchId") batchId: UUID, @Assisted("id") id: UUID?): ExtractionEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(ExtractionEditState(isNew = id == null, today = today, form = ExtractionForm(date = today), loading = id != null))
    val state: StateFlow<ExtractionEditState> = _state.asStateFlow()

    /** The removals as they are now, for the honey type of the chosen ones. */
    private var allRemovals: List<HarvestRemoval> = emptyList()

    init {
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch { harvest.observeBatch(batchId).first()?.let { batch -> _state.update { it.copy(batchCode = batch.code, batch = batch) } } }
        viewModelScope.launch {
            combine(removals.observeAll(), extractions.observeAll(), colonies.observeDisplayNames()) { removalList, extractionList, names ->
                allRemovals = removalList
                val own = id?.let { HarvestRemovals.of(it, removalList) }.orEmpty()
                (HarvestRemovals.open(removalList, extractionList) + own).distinctBy { it.meta.id }.sortedByDescending { it.date }
                    .map { AvailableRemoval(it.meta.id, names[it.colonyId], it.date, it.combs, it.amount, it.amountEntered, it.honeyType) }
            }.collect { available -> _state.update { it.copy(available = available) } }
        }
        if (id == null) {
            // WA-02: a new extraction gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        } else {
            viewModelScope.launch {
                val extraction = extractions.observeOfBatch(batchId).first().find { it.meta.id == id }
                val chosen = HarvestRemovals.of(id, removals.observeAll().first()).map { it.meta.id }.toSet()
                _state.update {
                    if (extraction == null) {
                        it.copy(loading = false, closed = true)
                    } else {
                        it.copy(
                            loading = false,
                            form = ExtractionForm(
                                extraction.date, extraction.personId, chosen, extraction.amount.toKilograms(), amountTyped = true,
                                water = extraction.waterMilli?.let(::formatWater).orEmpty(),
                            ),
                        )
                    }
                }
            }
        }
    }

    fun update(form: ExtractionForm) = _state.update {
        // Typing the amount keeps it from following the chosen removals.
        it.copy(form = form.copy(amountTyped = form.amountTyped || form.amountKg != it.form.amountKg), errors = emptyMap())
    }

    /** Takes a removal into the extraction or out of it; the amount follows the estimate until it is typed (HV-22). */
    fun toggle(removalId: UUID) = _state.update { state ->
        val selected = if (removalId in state.form.selected) state.form.selected - removalId else state.form.selected + removalId
        val withSelection = state.copy(form = state.form.copy(selected = selected))
        val preset = withSelection.estimate?.toKilograms()
        withSelection.copy(form = withSelection.form.let { form -> if (form.amountTyped || preset == null) form else form.copy(amountKg = preset) })
    }

    fun save() = persist(newBatchType = null, ask = true)

    /** HV-23: the answer to the question about the honey type; null keeps the type of the batch. */
    fun answer(type: String?) {
        _state.update { it.copy(question = null) }
        persist(newBatchType = type, ask = false)
    }

    private fun persist(newBatchType: String?, ask: Boolean) {
        val form = _state.value.form
        viewModelScope.launch {
            val batch = harvest.observeBatch(batchId).first()
            var batchType = newBatchType
            if (ask && batch != null) {
                val types = HoneyTypes.used(form.selected.mapNotNull { sel -> allRemovals.find { it.meta.id == sel } }.map { it.honeyType }, emptyList())
                val own = batch.honeyType?.trim().orEmpty()
                val differing = types.filter { !it.equals(own, ignoreCase = true) }
                when {
                    types.isEmpty() || differing.isEmpty() -> Unit
                    own.isEmpty() && types.size == 1 -> batchType = types.single()
                    else -> {
                        _state.update { it.copy(question = TypeQuestion(if (own.isEmpty()) types else differing, own.ifEmpty { null })) }
                        return@launch
                    }
                }
            }
            val input = HarvestExtractionInput(batchId, form.date, form.personId, form.amountKg, form.water)
            val result = if (id == null) extractions.record(input, form.selected) else extractions.update(id, input, form.selected)
            when (result) {
                is WriteResult.Saved -> {
                    if (batch != null && batchType != null) harvest.updateBatch(batchId, batch.toInput(batchType))
                    _state.update { it.copy(errors = emptyMap(), closed = true) }
                }
                is WriteResult.Rejected -> _state.update { it.copy(errors = result.errors.toFieldErrors()) }
                WriteResult.NotFound -> _state.update { it.copy(closed = true) }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            extractions.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun HarvestBatch.toInput(honeyType: String) = toInput().copy(honeyType = honeyType)

/** HQ-17: a water content in % × 1000 as it is typed again: a point, no trailing zeros. */
internal fun formatWater(milli: Int): String = BigDecimal(milli).movePointLeft(3).stripTrailingZeros().toPlainString()

/** An amount as it is typed again: kg with a point, no trailing zeros. */
private fun Grams.toKilograms(): String = BigDecimal(value).movePointLeft(3).stripTrailingZeros().toPlainString()

private fun Set<ValidationError>.toFieldErrors(): Map<ExtractionField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.DATE_IN_FUTURE -> ExtractionField.DATE to error
        ValidationError.AMOUNT_INVALID_FORMAT, ValidationError.AMOUNT_TOO_MANY_DECIMALS, ValidationError.AMOUNT_NOT_POSITIVE,
        ValidationError.AMOUNT_TOO_LARGE -> ExtractionField.AMOUNT to error
        ValidationError.WATER_OUT_OF_RANGE, ValidationError.NUMBER_INVALID_FORMAT, ValidationError.NUMBER_TOO_MANY_DECIMALS -> ExtractionField.WATER to error
        else -> null
    }
}.toMap()
