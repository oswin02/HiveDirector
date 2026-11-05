package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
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
    /** HM-26: picked from [ColonyEditState.queenYears], or null when not given. */
    val queenYear: Int? = null,
    val queenMarked: Boolean? = null,
    val queenNotes: String = "",
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    val inspectionIntervalDays: String = "",
    val notes: String = "",
    /** HM-21: hive to place a new colony in, or null. */
    val hiveId: UUID? = null,
)

/** Fields that can show an error message. */
enum class ColonyField { NAME, QUEEN_YEAR, INTERVAL, HIVE }

data class HiveOption(val id: UUID, val name: String)

/** A queen year to pick, with its marking colour (HM-23). */
data class QueenYearOption(val year: Int, val colour: QueenColour?)

data class ColonyEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: ColonyForm = ColonyForm(),
    /** HM-21: active hives without a colony, by number. */
    val freeHives: List<HiveOption> = emptyList(),
    /** HM-26: the queen years to pick from, newest first. */
    val queenYears: List<QueenYearOption> = emptyList(),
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
 * Creates a colony when [id] is null, otherwise edits it (HM-20–22, HM-24, HM-26, HM-27). A new colony starts in
 * [hiveId] when given (HM-39); a hive scanned from the picker is chosen (HM-40).
 */
@HiltViewModel(assistedFactory = ColonyEditViewModel.Factory::class)
class ColonyEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("hiveId") hiveId: UUID?,
    private val colonies: ColonyRepository,
    hives: HiveRepository,
    private val picked: PickedHive,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("hiveId") hiveId: UUID?): ColonyEditViewModel
    }

    private val thisYear = clock.now().atZone(zones.zone()).year

    private val _state = MutableStateFlow(
        ColonyEditState(
            isNew = id == null,
            loading = id != null,
            // HM-39: a new colony from an empty hive has this hive chosen.
            form = ColonyForm(hiveId = hiveId),
            queenYears = queenYearOptions(thisYear, stored = null),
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
            combine(hives.observeAll(), colonies.observeOpenPlacements()) { hiveList, open ->
                hiveList
                    .filter { it.status == HiveStatus.ACTIVE && Placements.currentColony(it.meta.id, open) == null }
                    .map { HiveOption(it.meta.id, it.displayName) }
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
                        it.copy(loading = false, form = colony.toForm(), queenYears = queenYearOptions(thisYear, colony.queenYear))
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
            queenYear = form.queenYear,
            queenMarked = form.queenMarked,
            queenNotes = form.queenNotes,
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

/** Number of past years offered for the queen year besides the current one; queens rarely live longer. */
private const val QUEEN_YEARS_BACK = 6

/** HM-26: the current year back to [QUEEN_YEARS_BACK] years ago, newest first, plus an older [stored] year. */
private fun queenYearOptions(thisYear: Int, stored: Int?): List<QueenYearOption> {
    val recent = (thisYear downTo thisYear - QUEEN_YEARS_BACK).toList()
    val years = if (stored != null && stored !in recent) recent + stored else recent
    return years.map { QueenYearOption(it, QueenColour.forYear(it)) }
}

private fun Colony.toForm() = ColonyForm(
    name = name.orEmpty(),
    origin = origin,
    originNotes = originNotes.orEmpty(),
    queenYear = queenYear,
    queenMarked = queenMarked,
    queenNotes = queenNotes.orEmpty(),
    status = status,
    inspectionIntervalDays = inspectionIntervalDays?.toString().orEmpty(),
    notes = notes.orEmpty(),
)

private fun Set<ValidationError>.toFieldErrors(): Map<ColonyField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): ColonyField? = when (this) {
    ValidationError.NAME_MISSING -> ColonyField.NAME
    ValidationError.QUEEN_YEAR_OUT_OF_RANGE -> ColonyField.QUEEN_YEAR
    ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE -> ColonyField.INTERVAL
    // HM-21: the chosen hive was taken or retired in the meantime.
    ValidationError.HIVE_OCCUPIED, ValidationError.HIVE_RETIRED, ValidationError.HIVE_NOT_FOUND -> ColonyField.HIVE
    else -> null
}
