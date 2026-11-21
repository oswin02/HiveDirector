package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

data class ColonyVarroaState(
    val loading: Boolean = true,
    /** BT-11: the tests of the colony, newest first. */
    val rows: List<VarroaRow> = emptyList(),
    /** QN-17, BU-02: the breeding functions show only in the extended view; the records stay. */
    val extended: Boolean = true,
)

/** BT-09 to BT-11: the Varroa tests of a colony. */
@HiltViewModel(assistedFactory = ColonyVarroaViewModel.Factory::class)
class ColonyVarroaViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    tests: VarroaTestRepository,
    queens: QueenRepository,
    view: ViewMode,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyVarroaViewModel
    }

    // Eagerly: the section stays current while a form is on top of the colony.
    val state: StateFlow<ColonyVarroaState> = combine(
        tests.observeNeedleTests(),
        tests.observeSugarTests(),
        queens.observeAssignments(),
        queens.observeAll(),
        view.extended,
    ) { needles, sugars, assignments, queenList, open ->
        ColonyVarroaState(
            loading = false,
            rows = varroaRows(needles.filter { it.colonyId == colonyId }, sugars.filter { it.colonyId == colonyId }, assignments, queenList),
            extended = open,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyVarroaState())

}
