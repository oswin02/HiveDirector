package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.calculation.seriesNames
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** Fields that can show an error message. */
enum class MoveField { HIVE, DATE }

data class MoveColonyState(
    /** The day of the move; today by default (HM-36: not in the future). */
    val date: LocalDate,
    /** The last day that can be picked. */
    val today: LocalDate = date,
    val loading: Boolean = true,
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    /** The hive the colony lives in now; null means the colony is placed, not moved (HM-32). */
    val currentHiveName: String? = null,
    /** HM-31: active hives without a colony. */
    val freeHives: List<HiveOption> = emptyList(),
    val hiveId: UUID? = null,
    val errors: Map<MoveField, ValidationError> = emptyMap(),
    /** Saved, or the colony is gone or no longer active (HM-37). */
    val closed: Boolean = false,
) {
    val canSave: Boolean get() = hiveId != null
}

/** Moves a colony to another hive on a date (HM-30), or places a colony without a hive (HM-31, HM-32, HM-36–38). */
@HiltViewModel(assistedFactory = MoveColonyViewModel.Factory::class)
class MoveColonyViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val colonies: ColonyRepository,
    hives: HiveRepository,
    private val picked: PickedHive,
    inRearing: HivesInRearing,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): MoveColonyViewModel
    }

    private val _state = MutableStateFlow(MoveColonyState(date = clock.now().atZone(zones.zone()).toLocalDate()))
    val state: StateFlow<MoveColonyState> = _state.asStateFlow()

    /** Whether the colony has an open placement, so saving moves it instead of placing it. */
    private var placed = false

    init {
        // HM-40: only a hive scanned from this picker counts.
        picked.clear()
        viewModelScope.launch {
            picked.hive.filterNotNull().collect { hive ->
                selectHive(hive)
                picked.clear()
            }
        }
        viewModelScope.launch {
            val colony = colonies.observe(id).first()
            if (colony == null || colony.status != ColonyStatus.ACTIVE) {
                _state.update { it.copy(loading = false, closed = true) }
                return@launch
            }
            val current = Placements.currentHive(id, colonies.observePlacements(id).first())
            placed = current != null
            _state.update { it.copy(colonyName = colonies.observeDisplayNames().first()[id]) }
            combine(hives.observeAll(), colonies.observeOpenPlacements(), inRearing.observe()) { hiveList, open, nucs ->
                val free = hiveList
                    .filter { it.status == HiveStatus.ACTIVE && Placements.currentColony(it.meta.id, open) == null }
                    .map { HiveOption(it.meta.id, it.displayName, nucs[it.meta.id].seriesNames()) }
                free to hiveList.find { it.meta.id == current }?.displayName
            }.collect { (free, currentName) ->
                _state.update { it.copy(loading = false, freeHives = free, currentHiveName = currentName) }
            }
        }
    }

    fun selectHive(hiveId: UUID) = _state.update { it.copy(hiveId = hiveId, errors = it.errors - MoveField.HIVE) }

    fun setDate(date: LocalDate) = _state.update { it.copy(date = date, errors = it.errors - MoveField.DATE) }

    fun save() {
        val state = _state.value
        val hiveId = state.hiveId ?: return
        viewModelScope.launch {
            val result = if (placed) colonies.move(id, hiveId, state.date) else colonies.place(id, Placing(hiveId, state.date))
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }
}

private fun Set<ValidationError>.toFieldErrors(): Map<MoveField, ValidationError> =
    associateBy { error ->
        when (error) {
            ValidationError.DATE_IN_FUTURE, ValidationError.END_BEFORE_START, ValidationError.PLACEMENT_OVERLAPS -> MoveField.DATE
            // HIVE_OCCUPIED, HIVE_RETIRED, HIVE_NOT_FOUND and COLONY_NOT_ACTIVE: the move as a whole is not possible.
            else -> MoveField.HIVE
        }
    }
