package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** One queen of the colony's queen history, with her dates (QN-11). */
data class ColonyQueenRow(
    val queenId: UUID,
    val year: Int?,
    val number: String?,
    val line: String?,
    val from: LocalDate,
    val to: LocalDate?,
) {
    val colour: QueenColour? get() = QueenColour.forYear(year)
}

data class ColonyQueenState(val loading: Boolean = true, val current: ColonyQueenRow? = null, val history: List<ColonyQueenRow> = emptyList())

/** QN-11: the current queen of a colony and every queen it had, newest first. */
@HiltViewModel(assistedFactory = ColonyQueenViewModel.Factory::class)
class ColonyQueenViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    queens: QueenRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyQueenViewModel
    }

    // Eagerly: the section stays current while the colony is on the back stack, e.g. after a queen was assigned.
    val state: StateFlow<ColonyQueenState> = combine(queens.observeAll(), queens.observeAssignments()) { queenList, assignments ->
        val byId = queenList.associateBy { it.meta.id }
        // An assignment whose queen is deleted shows no queen (sync format 14).
        val rows = Queens.history(colonyId, assignments).mapNotNull { assignment ->
            byId[assignment.queenId]?.let { ColonyQueenRow(it.meta.id, it.year, it.studbookNumber, it.line, assignment.from, assignment.to) }
        }
        val current = Queens.current(colonyId, assignments)
        ColonyQueenState(loading = false, current = current?.let { c -> rows.firstOrNull { it.queenId == c.queenId && it.to == null } }, history = rows)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyQueenState())
}
