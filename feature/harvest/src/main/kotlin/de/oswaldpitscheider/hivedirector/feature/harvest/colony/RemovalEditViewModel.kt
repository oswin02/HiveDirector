package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed or picked. */
data class RemovalForm(
    val date: LocalDate,
    /** WA-02: who took the honey. */
    val personId: UUID? = null,
    /** HV-23: free text. */
    val honeyType: String = "",
    /** HV-16: full combs of the honey chamber. */
    val combs: String = "",
    /** HV-13: the amount in kg when it was weighed. */
    val amountKg: String = "",
)

/** Fields that can show an error message. */
enum class RemovalField { DATE, COMBS, AMOUNT }

data class RemovalEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: RemovalForm,
    val loading: Boolean = false,
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    val errors: Map<RemovalField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the removal no longer exists. */
    val closed: Boolean = false,
    val people: List<Person> = emptyList(),
    /** HV-17: the weight of a full honey comb of the colony's hive type; null when none is set. */
    val combWeight: Grams? = null,
    /** HV-18: honey can be removed from the hive type of the colony. */
    val allowed: Boolean = true,
    /** HV-16: the colony lives in a Dadant hive, where a full comb of the brood chamber counts as 2. */
    val broodCombCountsTwice: Boolean = false,
    /** HV-23: the honey types used before, each once. */
    val honeyTypes: List<String> = emptyList(),
) {
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** Records a new honey removal of [colonyId] when [id] is null, otherwise edits it (HV-13, HV-19). */
@HiltViewModel(assistedFactory = RemovalEditViewModel.Factory::class)
class RemovalEditViewModel @AssistedInject constructor(
    @Assisted("colonyId") private val colonyId: UUID,
    @Assisted("id") private val id: UUID?,
    private val removals: HarvestRemovalRepository,
    harvest: HarvestRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    ownTypes: OwnHiveTypeRepository,
    typeSettings: HiveTypeSettingRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("colonyId") colonyId: UUID, @Assisted("id") id: UUID?): RemovalEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(RemovalEditState(isNew = id == null, today = today, form = RemovalForm(date = today), loading = id != null))
    val state: StateFlow<RemovalEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            colonies.observeDisplayNames().first()[colonyId].let { name -> _state.update { it.copy(colonyName = name) } }
        }
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch {
            combine(
                colonies.observeOpenPlacements(), hives.observeAll(), ownTypes.observeAll(), typeSettings.observeAll(),
            ) { placements, hiveList, own, changed ->
                val hive = HoneyRemovals.hiveOf(colonyId, placements, hiveList)
                Triple(
                    HoneyRemovals.combWeight(colonyId, placements, hiveList, own, changed),
                    HoneyRemovals.allowed(colonyId, placements, hiveList, own, changed),
                    hive?.type == HiveType.DADANT,
                )
            }.collect { (weight, allowed, dadant) ->
                _state.update { it.copy(combWeight = weight, allowed = allowed, broodCombCountsTwice = dadant) }
            }
        }
        viewModelScope.launch {
            combine(removals.observeAll(), harvest.observeBatches()) { removalList, batches ->
                (removalList.mapNotNull { it.honeyType } + batches.mapNotNull { it.honeyType })
                    .distinctBy { it.lowercase() }
                    .sortedWith(NaturalOrder)
            }.collect { types -> _state.update { it.copy(honeyTypes = types) } }
        }
        if (id == null) {
            // WA-02: a new removal gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        } else {
            viewModelScope.launch {
                val removal = removals.observeAll().first().find { it.meta.id == id }
                _state.update { if (removal == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = removal.toForm()) }
            }
        }
    }

    fun update(form: RemovalForm) = _state.update { it.copy(form = form) }

    fun save() {
        val current = _state.value
        val form = current.form
        val input = HarvestRemovalInput(colonyId, form.date, form.combs, form.amountKg, form.honeyType, form.personId)
        viewModelScope.launch {
            val result = if (id == null) removals.create(input, current.combWeight) else removals.update(id, input, current.combWeight)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(errors = emptyMap(), closed = true)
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
            removals.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun HarvestRemoval.toForm() = RemovalForm(
    date = date,
    personId = personId,
    honeyType = honeyType.orEmpty(),
    combs = combs?.toString().orEmpty(),
    amountKg = if (amountEntered) amount?.toKilogramsInput().orEmpty() else "",
)

/** A weight as it is typed again: kg with a point, no trailing zeros. */
private fun Grams.toKilogramsInput(): String = java.math.BigDecimal(value).movePointLeft(3).stripTrailingZeros().toPlainString()

private fun Set<ValidationError>.toFieldErrors(): Map<RemovalField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): RemovalField? = when (this) {
    ValidationError.DATE_IN_FUTURE -> RemovalField.DATE
    ValidationError.REMOVAL_AMOUNT_MISSING, ValidationError.COMBS_OUT_OF_RANGE, ValidationError.NUMBER_INVALID_FORMAT -> RemovalField.COMBS
    ValidationError.AMOUNT_INVALID_FORMAT, ValidationError.AMOUNT_TOO_MANY_DECIMALS, ValidationError.AMOUNT_NOT_POSITIVE,
    ValidationError.AMOUNT_TOO_LARGE -> RemovalField.AMOUNT
    else -> null
}
