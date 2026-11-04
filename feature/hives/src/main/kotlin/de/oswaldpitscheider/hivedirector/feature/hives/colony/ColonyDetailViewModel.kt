package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyNames
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.RECENT_ENTRIES
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** One placement in the colony's history (HM-33). [hiveName] is null for a deleted hive (HM-18). */
data class ColonyPlacementRow(val hiveId: UUID, val hiveName: String?, val from: LocalDate, val to: LocalDate?)

data class ColonyDetail(
    /** LO-08: the display name; null without a name and a hive. */
    val name: String?,
    val status: ColonyStatus,
    /** The hive of the open placement, or null (HM-33). */
    val hiveId: UUID?,
    val hiveName: String?,
    /** LF-08: the apiary of the current hive, or null. */
    val apiaryName: String?,
    val queenYear: Int?,
    /** HM-23: calculated from [queenYear], null without it. */
    val queenColour: QueenColour?,
    val queenMarked: Boolean?,
    val queenNotes: String?,
    val origin: ColonyOrigin?,
    val originNotes: String?,
    val inspectionIntervalDays: Int?,
    val notes: String?,
    val history: List<ColonyPlacementRow>,
    /** HM-41: older placements are left out; "Show all" opens the colony history. */
    val morePlacements: Boolean = false,
)

data class ColonyDetailState(
    val content: ScreenState<ColonyDetail> = ScreenState.Loading,
    val confirmingDelete: Boolean = false,
    /** The colony was deleted or no longer exists. */
    val closed: Boolean = false,
)

@HiltViewModel(assistedFactory = ColonyDetailViewModel.Factory::class)
class ColonyDetailViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): ColonyDetailViewModel
    }

    private val confirmingDelete = MutableStateFlow(false)

    private val detail = combine(
        colonies.observe(id),
        colonies.observePlacements(id),
        hives.observeAll(),
        apiaries.observeAll(),
    ) { colony, placements, hiveList, apiaryList ->
        if (colony == null) return@combine null
        val hiveNames = hiveList.associate { it.meta.id to it.displayName }
        val hiveId = Placements.currentHive(id, placements)
        val apiaryId = hiveList.firstOrNull { it.meta.id == hiveId }?.apiaryId
        ColonyDetail(
            name = ColonyNames.displayName(colony, hiveList.firstOrNull { it.meta.id == hiveId }),
            status = colony.status,
            hiveId = hiveId,
            hiveName = hiveId?.let(hiveNames::get),
            apiaryName = apiaryList.firstOrNull { it.meta.id == apiaryId }?.name,
            queenYear = colony.queenYear,
            queenColour = QueenColour.forYear(colony.queenYear),
            queenMarked = colony.queenMarked,
            queenNotes = colony.queenNotes,
            origin = colony.origin,
            originNotes = colony.originNotes,
            inspectionIntervalDays = colony.inspectionIntervalDays,
            notes = colony.notes,
            history = placements.take(RECENT_ENTRIES).map { ColonyPlacementRow(it.hiveId, hiveNames[it.hiveId], it.from, it.to) },
            morePlacements = placements.size > RECENT_ENTRIES,
        )
    }

    // Eagerly: the detail stays current while the screen is on the back stack, e.g. after editing.
    val state: StateFlow<ColonyDetailState> = combine(detail, confirmingDelete) { detail, confirming ->
        ColonyDetailState(
            content = if (detail == null) ScreenState.Empty else ScreenState.Content(detail),
            confirmingDelete = confirming,
            closed = detail == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyDetailState())

    fun requestDelete() {
        confirmingDelete.value = true
    }

    fun dismissDelete() {
        confirmingDelete.value = false
    }

    /** HM-25: the repository deletes placements, inspections, treatments and tasks with the colony. */
    fun confirmDelete() {
        viewModelScope.launch {
            colonies.delete(id)
            confirmingDelete.value = false
        }
    }
}
