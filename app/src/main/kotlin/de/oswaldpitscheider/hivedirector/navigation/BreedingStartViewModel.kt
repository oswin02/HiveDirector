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
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationRoute
import de.oswaldpitscheider.hivedirector.feature.formation.FormedColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueensRoute
import de.oswaldpitscheider.hivedirector.feature.rearing.MatingStationListRoute
import de.oswaldpitscheider.hivedirector.feature.rearing.RearingListRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** A module of the area Breeding on its start page: a line with an optional [count] (CF-01). */
data class BreedingModule(@param:StringRes val title: Int, val route: NavKey, val count: Int?)

/**
 * CF-01, CF-15, RS-02, RS-20, RS-23: the modules of the area Breeding. Queens and colony formation are part of both views,
 * the rearing series and mating stations show only in the extended view (QN-17).
 */
@HiltViewModel
class BreedingStartViewModel @Inject constructor(
    queens: QueenRepository,
    formations: ColonyFormationRepository,
    rearing: RearingRepository,
    tasks: TaskRepository,
    view: ViewMode,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {
    /** RS-02: the number of running series, or null while the view does not show them. */
    private val running: Flow<Int?> = combine(view.extended, rearing.observeSeries(), tasks.observeOpen()) { extended, series, open ->
        val today = clock.now().atZone(zones.zone()).toLocalDate()
        val withTasks = open.mapNotNull { it.rearingSeriesId }.toSet()
        if (extended) series.count { RearingSchedule.isRunning(it, it.meta.id in withTasks, today) } else null
    }

    val state: StateFlow<List<BreedingModule>> = combine(queens.observeAll(), formations.observeAll(), running) { queenList, formationList, running ->
        val year = clock.now().atZone(zones.zone()).year
        modules(
            activeQueens = queenList.count { it.status == QueenStatus.ACTIVE },
            formedThisYear = formationList.count { it.date.year == year },
            runningSeries = running,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), modules(activeQueens = 0, formedThisYear = 0, runningSeries = null))

    /** [runningSeries] is null while the view shows neither rearing series nor mating stations (RS-20). */
    private fun modules(activeQueens: Int, formedThisYear: Int, runningSeries: Int?) = listOfNotNull(
        BreedingModule(R.string.app_breeding_queens, QueensRoute, activeQueens),
        BreedingModule(R.string.app_breeding_formation, ColonyFormationRoute(), null),
        BreedingModule(R.string.app_breeding_formed, FormedColoniesRoute, formedThisYear),
        runningSeries?.let { BreedingModule(R.string.app_breeding_rearing, RearingListRoute, it) },
        runningSeries?.let { BreedingModule(R.string.app_breeding_stations, MatingStationListRoute, null) },
    )
}
