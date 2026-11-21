package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ColonyVarroaState(
    val loading: Boolean = true,
    /** BT-11: the tests of the colony, newest first. */
    val rows: List<VarroaRow> = emptyList(),
    /** BT-12: why the colony is excluded from breeding, or null. */
    val exclusion: BreedingExclusion? = null,
    /** QN-17, BU-02: the breeding functions show only in the extended view; the records stay. */
    val extended: Boolean = true,
)

/** BT-09 to BT-12: the Varroa tests of a colony and its exclusion from breeding. */
@HiltViewModel(assistedFactory = ColonyVarroaViewModel.Factory::class)
class ColonyVarroaViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    tests: VarroaTestRepository,
    queens: QueenRepository,
    private val colonies: ColonyRepository,
    private val view: ViewMode,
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
        combine(colonies.observe(colonyId), view.extended) { colony, open -> colony to open },
    ) { needles, sugars, assignments, queenList, (colony, open) ->
        ColonyVarroaState(
            loading = false,
            rows = varroaRows(needles.filter { it.colonyId == colonyId }, sugars.filter { it.colonyId == colonyId }, assignments, queenList),
            exclusion = colony?.breedingExclusion,
            extended = open,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyVarroaState())

    /** BT-12: marks the colony as excluded from breeding, or removes the mark with null. */
    fun setExclusion(exclusion: BreedingExclusion?) {
        viewModelScope.launch { if (view.extended.first()) colonies.setBreedingExclusion(colonyId, exclusion) }
    }
}
