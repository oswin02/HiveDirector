package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** FD-10: the sum of the feedings of the current calendar year, one amount per unit, litres first. */
data class ColonyFeedings(val year: Int, val totals: List<Pair<FeedUnit, Int>>)

/** FD-10: the line "Fed in <year>" below the actions of the colony detail. */
@HiltViewModel(assistedFactory = ColonyFeedingsViewModel.Factory::class)
class ColonyFeedingsViewModel @AssistedInject constructor(
    @Assisted colonyId: UUID,
    feedings: FeedingRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyFeedingsViewModel
    }

    private val year = clock.now().atZone(zones.zone()).year

    val state: StateFlow<ColonyFeedings> = feedings.observeOfColony(colonyId)
        .map { ColonyFeedings(year, Feeding.yearTotal(it, year)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ColonyFeedings(year, emptyList()))
}

data class FeedingsState(
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    /** FD-11: newest year first. */
    val years: List<Feeding.Year> = emptyList(),
)

/** FD-11: the feedings of a colony, newest first, grouped by calendar year with the sums per feed and unit. */
@HiltViewModel(assistedFactory = FeedingsViewModel.Factory::class)
class FeedingsViewModel @AssistedInject constructor(
    @Assisted colonyId: UUID,
    feedings: FeedingRepository,
    colonies: ColonyRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): FeedingsViewModel
    }

    val state: StateFlow<FeedingsState> = combine(feedings.observeOfColony(colonyId), colonies.observeDisplayNames()) { records, names ->
        FeedingsState(names[colonyId], Feeding.yearsOf(records))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FeedingsState())
}
