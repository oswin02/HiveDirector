package de.oswaldpitscheider.hivedirector.navigation

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationRoute
import de.oswaldpitscheider.hivedirector.feature.formation.FormedColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueensRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** A module of the area Breeding on its start page: a line with an optional [count] (CF-01). */
data class BreedingModule(@param:StringRes val title: Int, val route: NavKey, val count: Int?)

/** CF-01, CF-15: the three modules of the area Breeding; nothing here depends on the view. */
@HiltViewModel
class BreedingStartViewModel @Inject constructor(
    queens: QueenRepository,
    formations: ColonyFormationRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {
    val state: StateFlow<List<BreedingModule>> = combine(queens.observeAll(), formations.observeAll()) { queenList, formationList ->
        val year = clock.now().atZone(zones.zone()).year
        listOf(
            BreedingModule(R.string.app_breeding_queens, QueensRoute, queenList.count { it.status == QueenStatus.ACTIVE }),
            BreedingModule(R.string.app_breeding_formation, ColonyFormationRoute(), null),
            BreedingModule(R.string.app_breeding_formed, FormedColoniesRoute, formationList.count { it.date.year == year }),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        listOf(
            BreedingModule(R.string.app_breeding_queens, QueensRoute, 0),
            BreedingModule(R.string.app_breeding_formation, ColonyFormationRoute(), null),
            BreedingModule(R.string.app_breeding_formed, FormedColoniesRoute, 0),
        ),
    )
}
