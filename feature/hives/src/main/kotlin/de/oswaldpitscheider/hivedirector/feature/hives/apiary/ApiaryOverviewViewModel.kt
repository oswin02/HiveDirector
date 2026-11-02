package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.toScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** LO-04: the apiary overview; LO-05: whether "Apiaries" starts with it or with the colony list. */
@HiltViewModel
class ApiaryOverviewViewModel @Inject constructor(
    apiaries: ApiaryRepository,
    hives: HiveRepository,
    colonies: ColonyRepository,
    inspections: InspectionRepository,
    treatments: TreatmentRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {
    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val records = combine(apiaries.observeAll(), hives.observeAll(), colonies.observeAll(), colonies.observeAllPlacements()) { a, h, c, p ->
        Records(a, h, c, p)
    }

    val state: StateFlow<ScreenState<List<ApiaryOverviewItem>>> =
        combine(records, inspections.observeAll(), treatments.observeAll(), settings.seasonIntervals) { r, inspectionList, treatmentList, seasons ->
            ApiaryOverviewItems.build(r.apiaries, r.hives, r.colonies, r.placements, inspectionList, treatmentList, seasons, today).toScreenState()
        }.flowOn(computation).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScreenState.Loading)

    /** Null while the apiaries are read. */
    val startsWithColonies: StateFlow<Boolean?> = apiaries.observeAll()
        .map { it.size <= 1 }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private data class Records(
        val apiaries: List<Apiary>,
        val hives: List<Hive>,
        val colonies: List<Colony>,
        val placements: List<ColonyPlacement>,
    )
}
