package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

/** A queen in the list with what tells her apart (QN-01 to QN-03). */
data class QueenRow(
    val id: UUID,
    val year: Int?,
    val colour: QueenColour?,
    val number: String?,
    val line: String?,
    val status: QueenStatus,
    /** The colony she heads, or null. */
    val colonyName: String?,
)

data class QueenListState(val loading: Boolean = true, val showAll: Boolean = false, val rows: List<QueenRow> = emptyList())

/** QN-01 to QN-03: the queens of the operation, the active ones unless all are asked for. */
@HiltViewModel
class QueenListViewModel @Inject constructor(queens: QueenRepository, colonies: ColonyRepository) : ViewModel() {
    private val showAll = MutableStateFlow(false)

    val state: StateFlow<QueenListState> = combine(
        queens.observeAll(),
        queens.observeAssignments(),
        colonies.observeDisplayNames(),
        showAll,
    ) { queenList, assignments, names, all ->
        val heading = Queens.currentByColony(assignments).values.associate { it.queenId to it.colonyId }
        QueenListState(
            loading = false,
            showAll = all,
            rows = queenList.filter { all || it.status == QueenStatus.ACTIVE }.map { queen ->
                QueenRow(
                    queen.meta.id, queen.year, QueenColour.forYear(queen.year), queen.studbookNumber, queen.line, queen.status,
                    heading[queen.meta.id]?.let(names::get),
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QueenListState())

    fun showAll(all: Boolean) {
        showAll.value = all
    }
}
