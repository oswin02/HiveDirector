package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.calculation.seriesNames
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields as typed or picked. */
data class ColonyForm(
    val name: String = "",
    val origin: ColonyOrigin? = null,
    val originNotes: String = "",
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    val inspectionIntervalDays: String = "",
    val notes: String = "",
    /** HM-21: hive to place a new colony in, or null. */
    val hiveId: UUID? = null,
)

/** Fields that can show an error message. */
enum class ColonyField { NAME, INTERVAL, HIVE }

/** [matingNucOf] names the running series the hive is a mating nuc of; it can still be chosen (RS-33). */
data class HiveOption(val id: UUID, val name: String, val matingNucOf: String? = null)


data class ColonyEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: ColonyForm = ColonyForm(),
    /** HM-21: active hives without a colony, by number. */
    val freeHives: List<HiveOption> = emptyList(),
    val errors: Map<ColonyField, ValidationError> = emptyMap(),
    /** HM-24: the chosen status ends the colony's open placement when saved. */
    val leavesHive: Boolean = false,
    /** Set when a new colony was saved, so its detail can open. */
    val createdId: UUID? = null,
    /** The screen should close: saved, or the colony no longer exists. */
    val closed: Boolean = false,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

/**
 * Creates a colony when [id] is null, otherwise edits it (HM-20–22, HM-24, HM-27). Its queen is a record of her own (QN-10). A new colony starts in
 * [hiveId] when given (HM-39); a hive scanned from the picker is chosen (HM-40).
 */
@HiltViewModel(assistedFactory = ColonyEditViewModel.Factory::class)
class ColonyEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("hiveId") hiveId: UUID?,
    private val colonies: ColonyRepository,
    hives: HiveRepository,
    private val picked: PickedHive,
    inRearing: HivesInRearing,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("hiveId") hiveId: UUID?): ColonyEditViewModel
    }

    private val _state = MutableStateFlow(
        ColonyEditState(
            isNew = id == null,
            loading = id != null,
            // HM-39: a new colony from an empty hive has this hive chosen.
            form = ColonyForm(hiveId = hiveId),
        ),
    )
    val state: StateFlow<ColonyEditState> = _state.asStateFlow()

    /** Whether the edited colony lives in a hive right now. */
    private var placed = false

    init {
        // HM-40: only a hive scanned from this picker counts.
        picked.clear()
        viewModelScope.launch {
            picked.hive.filterNotNull().collect { hive ->
                _state.update { it.copy(form = it.form.copy(hiveId = hive), errors = it.errors - ColonyField.HIVE) }
                picked.clear()
            }
        }
        viewModelScope.launch {
            combine(hives.observeAll(), colonies.observeOpenPlacements(), inRearing.observe()) { hiveList, open, nucs ->
                hiveList
                    .filter { it.status == HiveStatus.ACTIVE && Placements.currentColony(it.meta.id, open) == null }
                    .map { HiveOption(it.meta.id, it.displayName, nucs[it.meta.id].seriesNames()) }
            }.collect { free -> _state.update { it.copy(freeHives = free) } }
        }
        if (id != null) {
            viewModelScope.launch {
                val colony = colonies.observe(id).first()
                placed = Placements.currentHive(id, colonies.observePlacements(id).first()) != null
                _state.update {
                    if (colony == null) {
                        it.copy(loading = false, closed = true)
                    } else {
                        it.copy(loading = false, form = colony.toForm())
                    }
                }
            }
        }
    }

    fun update(form: ColonyForm) = _state.update {
        it.copy(form = form, leavesHive = placed && form.status != ColonyStatus.ACTIVE)
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    /** HM-25: the repository deletes placements, inspections, treatments and tasks with the colony. */
    fun confirmDelete() {
        val colonyId = id ?: return
        viewModelScope.launch {
            colonies.delete(colonyId)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    fun save() {
        val form = _state.value.form
        val interval = parseWholeNumber(form.inspectionIntervalDays)
        val formatErrors = buildMap {
            if (interval is Validated.Invalid) put(ColonyField.INTERVAL, ValidationError.NUMBER_INVALID_FORMAT)
        }
        if (formatErrors.isNotEmpty()) {
            _state.update { it.copy(errors = formatErrors) }
            return
        }
        val input = ColonyInput(
            name = form.name,
            origin = form.origin,
            originNotes = form.originNotes,
            status = form.status,
            inspectionIntervalDays = (interval as Validated.Valid).value,
            notes = form.notes,
        )
        viewModelScope.launch {
            val result = if (id == null) {
                colonies.create(input, form.hiveId?.let { Placing(it) })
            } else {
                colonies.update(id, input)
            }
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(
                        errors = emptyMap(),
                        createdId = if (id == null) result.value.meta.id else null,
                        closed = true,
                    )
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }
}


private fun Colony.toForm() = ColonyForm(
    name = name.orEmpty(),
    origin = origin,
    originNotes = originNotes.orEmpty(),
    status = status,
    inspectionIntervalDays = inspectionIntervalDays?.toString().orEmpty(),
    notes = notes.orEmpty(),
)

private fun Set<ValidationError>.toFieldErrors(): Map<ColonyField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): ColonyField? = when (this) {
    ValidationError.NAME_MISSING -> ColonyField.NAME
    ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE -> ColonyField.INTERVAL
    // HM-21: the chosen hive was taken or retired in the meantime.
    ValidationError.HIVE_OCCUPIED, ValidationError.HIVE_RETIRED, ValidationError.HIVE_NOT_FOUND -> ColonyField.HIVE
    else -> null
}
