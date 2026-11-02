package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveNumbers
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.toScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.STOP_TIMEOUT_MS
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** One row of the hive list (HM-15, HM-34). */
data class HiveListItem(
    val id: UUID,
    val displayName: String,
    /** Shown next to the display name when the hive has a name of its own. */
    val number: String?,
    val retired: Boolean,
    /** The colony living in the hive, or null when it is empty. */
    val colonyName: String?,
    /** HM-13: another live hive has the same number, e.g. after a sync. */
    val sharedNumber: Boolean = false,
)

@HiltViewModel
class HiveListViewModel @Inject constructor(
    hives: HiveRepository,
    colonies: ColonyRepository,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {
    val state: StateFlow<ScreenState<List<HiveListItem>>> =
        combine(hives.observeAll(), colonies.observeAll(), colonies.observeOpenPlacements()) { hiveList, colonyList, open ->
            HiveListItems.build(hiveList, colonyList, open).toScreenState()
        }.flowOn(computation).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScreenState.Loading)

    private val _selection = MutableStateFlow<List<UUID>>(emptyList())

    /** Hives picked for printing labels (QR-10), in the order they were picked. */
    val selection: StateFlow<List<UUID>> = _selection.asStateFlow()

    fun toggleSelection(id: UUID) = _selection.update { if (id in it) it - id else it + id }

    fun clearSelection() = _selection.update { emptyList() }
}

/** The rows of the hive list (HM-13, HM-15, HM-34). */
internal object HiveListItems {
    fun build(hives: List<Hive>, colonies: List<Colony>, open: List<ColonyPlacement>): List<HiveListItem> {
        val colonyNames = colonies.associate { it.meta.id to it.name }
        val shared = HiveNumbers.shared(hives)
        return hives.map { hive ->
            HiveListItem(
                id = hive.meta.id,
                displayName = hive.displayName,
                number = hive.number.value.takeIf { it != hive.displayName },
                retired = hive.status == HiveStatus.RETIRED,
                colonyName = Placements.currentColony(hive.meta.id, open)?.let(colonyNames::get),
                sharedNumber = hive.meta.id in shared,
            )
        }
    }
}
