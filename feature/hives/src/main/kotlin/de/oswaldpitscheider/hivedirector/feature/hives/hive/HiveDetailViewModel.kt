package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveNumbers
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.RECENT_ENTRIES
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** One placement in the hive's history (HM-34); [colonyName] is null for a colony without a name. */
data class PlacementRow(val colonyName: String?, val from: LocalDate, val to: LocalDate?, val deleted: Boolean = false)

/** One stay in the hive's history of apiaries (WA-11); a null [apiaryName] is a deleted apiary. */
data class StayRow(val apiaryName: String?, val from: LocalDate, val to: LocalDate?)

data class HiveDetail(
    val displayName: String,
    val number: String,
    val apiaryName: String?,
    val retired: Boolean,
    val notes: String?,
    /** HT-07: null for a hive without a type. */
    val type: HiveTypeLabel? = null,
    /** HM-14: generated from number and id whenever shown, never stored. */
    val qrContent: String,
    /** HM-34: the colony living in the hive, or null when it is empty. */
    val currentColonyId: UUID?,
    val currentColony: String?,
    val history: List<PlacementRow>,
    /** WA-11: newest first. */
    val stays: List<StayRow> = emptyList(),
    /** HM-13: another live hive has the same number, e.g. after a sync. */
    val sharedNumber: Boolean = false,
    /** HM-39: the hive is empty and not retired, so a colony can be put in. */
    val canPutInColony: Boolean = false,
    /** HM-39: an active colony without a hive exists, so it can be offered. */
    val hasColonyWithoutHive: Boolean = false,
    /** HM-43: older placements are left out until "Show all". */
    val morePlacements: Boolean = false,
    /** HM-43: older stays are left out until "Show all". */
    val moreStays: Boolean = false,
)

data class HiveDetailState(
    val content: ScreenState<HiveDetail> = ScreenState.Loading,
    val confirmingDelete: Boolean = false,
    /** HM-16: the hive is occupied, so the app explains why it cannot be deleted. */
    val deleteBlocked: Boolean = false,
    /** The hive was deleted or no longer exists. */
    val closed: Boolean = false,
)

@HiltViewModel(assistedFactory = HiveDetailViewModel.Factory::class)
class HiveDetailViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val hives: HiveRepository,
    colonies: ColonyRepository,
    apiaries: ApiaryRepository,
    types: OwnHiveTypeRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): HiveDetailViewModel
    }

    private data class Dialogs(val confirmingDelete: Boolean = false, val deleteBlocked: Boolean = false)

    private val dialogs = MutableStateFlow(Dialogs())

    /** HM-43: whether "Show all" was tapped for the placements and for the stays. */
    private val showAll = MutableStateFlow(false to false)

    private val detail = combine(
        hives.observe(id),
        combine(colonies.observeAll(), colonies.observeOpenPlacements(), ::Pair),
        colonies.observePlacementsOfHive(id),
        combine(apiaries.observeAll(), hives.observeStays(id), ::Pair),
        combine(hives.observeAll(), showAll, types.observeAll(), ::Triple),
    ) { hive, (colonyList, open), placements, (apiaryList, stays), (hiveList, all, ownTypes) ->
        val (allPlacements, allStays) = all
        if (hive == null) return@combine null
        val retired = hive.status == HiveStatus.RETIRED
        val colonyId = Placements.currentColony(id, placements)
        val placed = open.map { it.colonyId }.toSet()
        val colonyNames = colonyList.associate { it.meta.id to it.name }
        val apiaryNames = apiaryList.associate { it.meta.id to it.name }
        HiveDetail(
            displayName = hive.displayName,
            number = hive.number.value,
            apiaryName = hive.apiaryId?.let(apiaryNames::get),
            retired = retired,
            notes = hive.notes,
            type = HiveTypes.label(hive, ownTypes.associate { it.meta.id to it.name }),
            qrContent = QrCode.encode(hive),
            currentColonyId = colonyId,
            currentColony = colonyId?.let(colonyNames::get),
            history = placements.recent(allPlacements).map { PlacementRow(colonyNames[it.colonyId], it.from, it.to, deleted = it.colonyId !in colonyNames) },
            stays = stays.recent(allStays).map { StayRow(apiaryNames[it.apiaryId], it.from, it.to) },
            morePlacements = !allPlacements && placements.size > RECENT_ENTRIES,
            moreStays = !allStays && stays.size > RECENT_ENTRIES,
            sharedNumber = id in HiveNumbers.shared(hiveList),
            canPutInColony = colonyId == null && !retired,
            hasColonyWithoutHive = colonyList.any { it.status == ColonyStatus.ACTIVE && it.meta.id !in placed },
        )
    }

    // Eagerly: the detail stays current while the screen is on the back stack, e.g. after editing.
    val state: StateFlow<HiveDetailState> = combine(detail, dialogs) { detail, dialogs ->
        HiveDetailState(
            content = if (detail == null) ScreenState.Empty else ScreenState.Content(detail),
            confirmingDelete = dialogs.confirmingDelete,
            deleteBlocked = dialogs.deleteBlocked,
            closed = detail == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HiveDetailState())

    fun requestDelete() {
        val occupied = (state.value.content as? ScreenState.Content)?.value?.currentColonyId != null
        dialogs.value = if (occupied) Dialogs(deleteBlocked = true) else Dialogs(confirmingDelete = true)
    }

    fun confirmDelete() {
        viewModelScope.launch {
            val result = hives.delete(id)
            // Saved closes the screen through the detail flow; a rejection means the hive became occupied.
            dialogs.update { Dialogs(deleteBlocked = result is WriteResult.Rejected) }
        }
    }

    fun showAllPlacements() = showAll.update { it.copy(first = true) }

    fun showAllStays() = showAll.update { it.copy(second = true) }

    fun dismissDialog() {
        dialogs.value = Dialogs()
    }
}

/** HM-43: the newest entries only, unless [all] were asked for. */
private fun <T> List<T>.recent(all: Boolean): List<T> = if (all) this else take(RECENT_ENTRIES)
