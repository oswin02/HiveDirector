package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.navigateLink
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.toScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** ACTIVE shows only active colonies; ALL also dead, merged, sold and absconded ones; OPEN_TODAY the active ones without an inspection today (WA-07). */
enum class ColonyFilter { ACTIVE, ALL, OPEN_TODAY }

data class ColonyListItem(
    val id: UUID,
    /** LO-08: the display name; null for a colony without a name and without a hive. */
    val name: String?,
    /** Display name of the hive the colony lives in, or null. */
    val hiveName: String?,
    val status: ColonyStatus,
    /** QN-16, HM-23, LF-03: the year of the current queen for the badge, or null. */
    val queenYear: Int?,
    /** LF-04: how long ago the latest inspection was. */
    val inspectionAge: InspectionAge = InspectionAge(InspectionAge.Unit.NONE, 0),
    /** LF-04: strength 1–5 of the latest inspection, or null when not assessed. */
    val strength: Int? = null,
    /** LF-05: withdrawal period and due inspection. */
    val notes: List<ColonyNote> = emptyList(),
    val inspectedToday: Boolean = false,
)

data class TodayProgress(val inspected: Int, val of: Int)

/** Colonies at one apiary; [apiaryName] is null for colonies without a hive or whose hive has no apiary. */
data class ColonyGroup(val apiaryName: String?, val colonies: List<ColonyListItem>)

data class ColonyListState(
    val filter: ColonyFilter = ColonyFilter.ACTIVE,
    /** LO-06: the search text and the apiary the list is limited to. */
    val query: String = "",
    val apiaryId: UUID? = null,
    /** LO-06: the apiaries to filter by, in natural order. */
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    val content: ScreenState<List<ColonyGroup>> = ScreenState.Loading,
    /** WA-08: the colonies selected at the apiary shown, in the order they were selected. */
    val selected: List<UUID> = emptyList(),
    /** AL-10: the geo link for "Navigate" of the apiary shown; null without coordinates or for all apiaries. */
    val navigateLink: String? = null,
    val todayProgress: TodayProgress? = null,
    /** LF-21: the question before the selected colonies are deleted. */
    val confirmingDelete: Boolean = false,
)

@HiltViewModel
class ColonyListViewModel @Inject constructor(
    private val colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    inspections: InspectionRepository,
    treatments: TreatmentRepository,
    settings: SettingsRepository,
    private val selection: ColonySelection,
    queens: QueenRepository,
    clock: Clock,
    zones: TimeZoneProvider,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {

    private val filter = MutableStateFlow(ColonyFilter.ACTIVE)

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    /** QN-16: the queens with their assignments, for the badge of each colony's current queen. */
    private val queenRecords = combine(queens.observeAll(), queens.observeAssignments()) { queenList, assignments -> queenList to assignments }

    private val records = combine(
        colonies.observeAll(),
        colonies.observeAllPlacements(),
        hives.observeAll(),
        apiaries.observeAll(),
        queenRecords,
    ) { colonyList, placements, hiveList, apiaryList, (queenList, assignments) -> Records(colonyList, placements, hiveList, apiaryList, queenList, assignments) }

    private val groups = combine(
        records,
        inspections.observeLatestPerColony(),
        treatments.observeAll(),
        settings.seasonIntervals,
    ) { records, inspectionList, treatmentList, seasons ->
        ColonyListItems.build(records.colonies, records.placements, records.hives, records.apiaries, inspectionList, treatmentList, seasons, today, records.queens, records.queenAssignments)
    }.flowOn(computation)

    private data class Records(
        val colonies: List<Colony>,
        val placements: List<ColonyPlacement>,
        val hives: List<Hive>,
        val apiaries: List<Apiary>,
        val queens: List<Queen>,
        val queenAssignments: List<QueenAssignment>,
    )

    private val query = MutableStateFlow("")
    private val confirmingDelete = MutableStateFlow(false)
    private val apiaryId = MutableStateFlow<UUID?>(null)

    /** WA-08, WA-19: where the selection is made: the apiary of the list, or null in the list of all colonies. */
    private val scope = MutableStateFlow<UUID?>(null)

    private val apiaryOptions = apiaries.observeAll().map { list -> list.map { it.meta.id to it.name } }

    /** The rows last built, for selecting all active colonies of an apiary whatever the search (WA-08). */
    @Volatile
    private var latestRows: List<ColonyRow> = emptyList()

    /** The rows the list shows, after search and filters, for selecting all of them (WA-19). */
    @Volatile
    private var latestShown: List<ColonyRow> = emptyList()

    /** AL-10: the geo link of each apiary with coordinates. */
    private val apiaryLinks = apiaries.observeAll().map { list -> list.mapNotNull { apiary -> apiary.navigateLink()?.let { apiary.meta.id to it } }.toMap() }

    private data class Around(val options: List<Pair<UUID, String>>, val selected: ColonySelection.Selected?, val links: Map<UUID, String>, val scope: UUID?, val confirmingDelete: Boolean)

    private val optionsAndSelection = combine(apiaryOptions, selection.selected, apiaryLinks, scope, confirmingDelete) { options, selected, links, scope, confirming -> Around(options, selected, links, scope, confirming) }

    val state: StateFlow<ColonyListState> =
        combine(groups, filter, query, apiaryId, optionsAndSelection) { rows, filter, query, apiaryId, (options, selected, links, scope, confirming) ->
            latestRows = rows
            val shown = rows.filter { row ->
                when (filter) {
                    ColonyFilter.ALL -> true
                    ColonyFilter.ACTIVE -> row.item.status == ColonyStatus.ACTIVE
                    ColonyFilter.OPEN_TODAY -> row.item.status == ColonyStatus.ACTIVE && !row.item.inspectedToday
                } &&
                    (apiaryId == null || row.apiaryId == apiaryId) &&
                    row.matches(query)
            }
            latestShown = shown
            val grouped = shown.groupBy({ it.apiaryName }, { it.item })
                .map { (apiaryName, colonies) -> ColonyGroup(apiaryName, colonies) }
                // By apiary name; the group without an apiary last.
                .sortedWith(compareBy(nullsLast(NaturalOrder)) { it.apiaryName })
            ColonyListState(
                filter = filter, query = query, apiaryId = apiaryId, apiaries = options, content = grouped.toScreenState(),
                selected = selected?.takeIf { it.apiaryId == scope }?.colonyIds.orEmpty(),
                navigateLink = apiaryId?.let(links::get),
                todayProgress = apiaryId?.let { rows.todayProgress(it) },
                confirmingDelete = confirming,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ColonyListState())

    /** WA-06: the active colonies of the apiary with an inspection today, out of all of them; null without active colonies. */
    private fun List<ColonyRow>.todayProgress(apiaryId: UUID): TodayProgress? {
        val active = filter { it.apiaryId == apiaryId && it.item.status == ColonyStatus.ACTIVE }
        return active.takeIf { it.isNotEmpty() }?.let { TodayProgress(inspected = it.count { row -> row.item.inspectedToday }, of = it.size) }
    }

    /** LO-06: while typing. */
    fun setQuery(query: String) {
        this.query.value = query
    }

    /** LO-06: null shows all apiaries. */
    fun setApiary(apiaryId: UUID?) {
        this.apiaryId.value = apiaryId
    }

    /** WA-08, WA-19: tapping a colony while selecting, or a long press, selects it or deselects it. */
    fun toggleSelection(colonyId: UUID) = selection.toggle(scope.value, colonyId)

    /** The list of one apiary (LO-04): shows only that apiary and selects at it. */
    fun showApiary(apiaryId: UUID) {
        this.apiaryId.value = apiaryId
        scope.value = apiaryId
    }

    /**
     * WA-08: all active colonies of the apiary at once, by hive number, whatever the search. WA-19: in the list of all
     * colonies the active ones the list shows.
     */
    fun selectAll() {
        val apiary = scope.value
        val rows = if (apiary != null) latestRows.filter { it.apiaryId == apiary } else latestShown
        selection.add(apiary, rows.filter { it.item.status == ColonyStatus.ACTIVE }.map { it.item.id })
    }

    fun clearSelection() = selection.clear()

    /** LF-21: asks before the selected colonies are deleted. */
    fun requestDelete() {
        confirmingDelete.value = true
    }

    fun dismissDelete() {
        confirmingDelete.value = false
    }

    /** LF-21, HM-25: deletes the selected colonies with their records, all or none. */
    fun confirmDelete() {
        val ids = selection.selected.value?.takeIf { it.apiaryId == scope.value }?.colonyIds.orEmpty()
        viewModelScope.launch {
            colonies.deleteAll(ids)
            selection.clear()
            confirmingDelete.value = false
        }
    }

    fun setFilter(filter: ColonyFilter) {
        this.filter.value = filter
    }
}
