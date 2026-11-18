package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** What the beekeeper chose so far. */
private data class AssignChoice(
    val colonyId: UUID?,
    val queenId: UUID?,
    val from: LocalDate,
    val previousStatus: QueenStatus? = QueenStatus.REPLACED,
    val error: ValidationError? = null,
    val closed: Boolean = false,
)

data class QueenAssignState(
    val loading: Boolean = true,
    /** The colony is fixed when the screen comes from it, the queen when it comes from her page. */
    val colonyFixed: Boolean = false,
    val queenFixed: Boolean = false,
    val colonyId: UUID? = null,
    val queenId: UUID? = null,
    /** QN-12: the colonies to pick, by display name. */
    val colonies: List<Pair<UUID, String>> = emptyList(),
    /** QN-10: the active queens that do not head the chosen colony. */
    val queens: List<QueenOption> = emptyList(),
    val from: LocalDate,
    val today: LocalDate = from,
    /** QN-13: the queen the colony has now, who leaves it, or null. */
    val previousQueen: QueenOption? = null,
    /** QN-13: what became of her; null keeps her status. */
    val previousStatus: QueenStatus? = QueenStatus.REPLACED,
    val error: ValidationError? = null,
    val closed: Boolean = false,
)

/** QN-10, QN-12, QN-13: a queen comes to a colony, from the colony ([colonyId]) or from her page ([queenId]). */
@HiltViewModel(assistedFactory = QueenAssignViewModel.Factory::class)
class QueenAssignViewModel @AssistedInject constructor(
    @Assisted("colonyId") colonyId: UUID?,
    @Assisted("queenId") queenId: UUID?,
    private val queens: QueenRepository,
    colonies: ColonyRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("colonyId") colonyId: UUID?, @Assisted("queenId") queenId: UUID?): QueenAssignViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val choice = MutableStateFlow(AssignChoice(colonyId, queenId, today))
    private val colonyFixed = colonyId != null
    private val queenFixed = queenId != null

    val state: StateFlow<QueenAssignState> = combine(
        queens.observeAll(),
        queens.observeAssignments(),
        colonies.observeDisplayNames(),
        choice,
    ) { queenList, assignments, names, choice ->
        val current = choice.colonyId?.let { Queens.current(it, assignments) }
        QueenAssignState(
            loading = false,
            colonyFixed = colonyFixed,
            queenFixed = queenFixed,
            colonyId = choice.colonyId,
            queenId = choice.queenId,
            colonies = names.entries.sortedBy { it.value.lowercase() }.map { it.key to it.value },
            queens = queenList.filter { it.status == QueenStatus.ACTIVE && it.meta.id != current?.queenId }.map { it.option() },
            from = choice.from,
            today = today,
            previousQueen = current?.takeIf { it.queenId != choice.queenId }?.let { c -> queenList.firstOrNull { it.meta.id == c.queenId }?.option() },
            previousStatus = choice.previousStatus,
            error = choice.error,
            closed = choice.closed,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QueenAssignState(from = today, today = today))

    fun selectColony(id: UUID) = choice.update { it.copy(colonyId = id, error = null) }

    fun selectQueen(id: UUID) = choice.update { it.copy(queenId = id, error = null) }

    fun selectFrom(date: LocalDate) = choice.update { it.copy(from = date, error = null) }

    fun selectPreviousStatus(status: QueenStatus?) = choice.update { it.copy(previousStatus = status) }

    fun save() {
        val value = choice.value
        val colonyId = value.colonyId ?: return choice.update { it.copy(error = ValidationError.COLONY_NOT_FOUND) }
        val queenId = value.queenId ?: return choice.update { it.copy(error = ValidationError.QUEEN_NOT_FOUND) }
        viewModelScope.launch {
            val result = queens.assign(queenId, QueenPlacing(colonyId, value.from, value.previousStatus))
            choice.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(error = result.errors.first())
                    WriteResult.NotFound -> it.copy(error = ValidationError.QUEEN_NOT_FOUND)
                    is WriteResult.Saved -> it.copy(error = null, closed = true)
                }
            }
        }
    }
}
