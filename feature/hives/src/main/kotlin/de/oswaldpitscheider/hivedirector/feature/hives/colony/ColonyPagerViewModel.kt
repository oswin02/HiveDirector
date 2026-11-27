package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/**
 * HM-46: the colonies a colony detail swipes through, in the order of the colony list for [scope] (LO-07, LO-14),
 * read once when the detail is opened, so that records changing meanwhile do not move the pages. Empty until read.
 */
@HiltViewModel(assistedFactory = ColonyPagerViewModel.Factory::class)
class ColonyPagerViewModel @AssistedInject constructor(
    @Assisted private val scope: ColonyScope,
    private val colonies: ColonyRepository,
    private val hives: HiveRepository,
    private val apiaries: ApiaryRepository,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(scope: ColonyScope): ColonyPagerViewModel
    }

    val order: StateFlow<List<UUID>> = flow {
        emit(combine(colonies.observeAll(), colonies.observeAllPlacements(), hives.observeAll(), apiaries.observeAll()) { colonyList, placements, hiveList, apiaryList ->
            // Only the order is needed, so no inspections and treatments are read.
            val rows = ColonyListItems.build(colonyList, placements, hiveList, apiaryList, emptyList(), emptyList(), SeasonIntervals.DEFAULT, LocalDate.ofEpochDay(0))
            val filter = if (scope.includeInactive) ColonyFilter.ALL else ColonyFilter.ACTIVE
            ColonyListItems.grouped(ColonyListItems.shown(rows, filter, scope.apiaryId, query = "")).flatMap { group -> group.colonies.map { it.id } }
        }.first())
    }.flowOn(computation).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
