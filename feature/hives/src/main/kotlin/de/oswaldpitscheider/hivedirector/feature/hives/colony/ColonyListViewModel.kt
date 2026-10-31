package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.toScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.STOP_TIMEOUT_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

/** ACTIVE shows only active colonies; ALL also dead, merged, sold and absconded ones. */
enum class ColonyFilter { ACTIVE, ALL }

data class ColonyListItem(
    val id: UUID,
    val name: String,
    /** Display name of the hive the colony lives in, or null. */
    val hiveName: String?,
    val status: ColonyStatus,
    /** HM-23: marking colour of the queen, or null without a queen year. */
    val queenColour: QueenColour?,
)

/** Colonies at one apiary; [apiaryName] is null for colonies without a hive or whose hive has no apiary. */
data class ColonyGroup(val apiaryName: String?, val colonies: List<ColonyListItem>)

data class ColonyListState(
    val filter: ColonyFilter = ColonyFilter.ACTIVE,
    val content: ScreenState<List<ColonyGroup>> = ScreenState.Loading,
)

@HiltViewModel
class ColonyListViewModel @Inject constructor(
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(ColonyFilter.ACTIVE)

    private val groups = combine(
        colonies.observeAll(),
        colonies.observeOpenPlacements(),
        hives.observeAll(),
        apiaries.observeAll(),
    ) { colonyList, open, hiveList, apiaryList ->
        val hivesById = hiveList.associateBy { it.meta.id }
        val apiaryNames = apiaryList.associate { it.meta.id to it.name }
        colonyList.map { colony ->
            val hive = Placements.currentHive(colony.meta.id, open)?.let(hivesById::get)
            val apiaryName = hive?.apiaryId?.let(apiaryNames::get)
            apiaryName to ColonyListItem(
                id = colony.meta.id,
                name = colony.name,
                hiveName = hive?.displayName,
                status = colony.status,
                queenColour = QueenColour.forYear(colony.queenYear),
            )
        }
    }

    val state: StateFlow<ColonyListState> = combine(groups, filter) { items, filter ->
        val shown = items.filter { (_, item) -> filter == ColonyFilter.ALL || item.status == ColonyStatus.ACTIVE }
        val grouped = shown.groupBy({ it.first }, { it.second })
            .map { (apiaryName, colonies) -> ColonyGroup(apiaryName, colonies) }
            // By apiary name; the group without an apiary last.
            .sortedWith(compareBy(nullsLast()) { it.apiaryName })
        ColonyListState(filter, grouped.toScreenState())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ColonyListState())

    fun setFilter(filter: ColonyFilter) {
        this.filter.value = filter
    }
}
