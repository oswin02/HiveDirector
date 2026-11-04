package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class PutInColonyState(
    /** The first day in the hive; today by default (HM-36: not in the future). */
    val date: LocalDate,
    /** The last day that can be picked. */
    val today: LocalDate = date,
    val loading: Boolean = true,
    val hiveName: String = "",
    /** Active colonies without a hive, with their display name (null without a name). */
    val colonies: List<Pair<UUID, String?>> = emptyList(),
    val colonyId: UUID? = null,
    val error: ValidationError? = null,
    /** Saved, or the hive is gone. */
    val closed: Boolean = false,
) {
    val canSave: Boolean get() = colonyId != null
}

/** HM-39: puts an existing active colony without a hive into the empty hive [hiveId] from a date. */
@HiltViewModel(assistedFactory = PutInColonyViewModel.Factory::class)
class PutInColonyViewModel @AssistedInject constructor(
    @Assisted private val hiveId: UUID,
    hives: HiveRepository,
    private val colonies: ColonyRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(hiveId: UUID): PutInColonyViewModel
    }

    private val _state = MutableStateFlow(PutInColonyState(date = clock.now().atZone(zones.zone()).toLocalDate()))
    val state: StateFlow<PutInColonyState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(hives.observe(hiveId), colonies.observeAll(), colonies.observeOpenPlacements(), colonies.observeDisplayNames()) { hive, all, open, names ->
                val placed = open.map { it.colonyId }.toSet()
                hive?.displayName to all.filter { it.status == ColonyStatus.ACTIVE && it.meta.id !in placed }.map { it.meta.id to names[it.meta.id] }
            }.collect { (hiveName, free) ->
                _state.update {
                    if (hiveName == null) it.copy(loading = false, closed = true) else it.copy(loading = false, hiveName = hiveName, colonies = free)
                }
            }
        }
    }

    fun selectColony(colonyId: UUID) = _state.update { it.copy(colonyId = colonyId, error = null) }

    fun setDate(date: LocalDate) = _state.update { it.copy(date = date, error = null) }

    fun save() {
        val state = _state.value
        val colonyId = state.colonyId ?: return
        viewModelScope.launch {
            val result = colonies.place(colonyId, Placing(hiveId, state.date))
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(error = result.errors.first())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(error = null, closed = true)
                }
            }
        }
    }
}
