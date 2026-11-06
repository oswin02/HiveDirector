package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveNumbers
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import kotlinx.coroutines.launch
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** LF-21: what the hive list asks or says about deleting the selected hives. */
sealed interface HiveListDelete {
    /** The question with the number of hives. */
    data class Confirm(val count: Int) : HiveListDelete

    /** HM-16: [occupied] of the selected hives hold a colony, so none is deleted. */
    data class Blocked(val occupied: Int) : HiveListDelete
}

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
    /** HT-07: null for a hive without a type. */
    val type: HiveTypeLabel? = null,
)

@HiltViewModel
class HiveListViewModel @Inject constructor(
    private val hives: HiveRepository,
    colonies: ColonyRepository,
    apiaries: ApiaryRepository,
    types: OwnHiveTypeRepository,
    typeSettings: HiveTypeSettingRepository,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    private val _apiaryId = MutableStateFlow<UUID?>(null)

    /** LO-06: the search text and the apiary the list is limited to. */
    val query: StateFlow<String> = _query.asStateFlow()
    val apiaryId: StateFlow<UUID?> = _apiaryId.asStateFlow()

    private val _typeFilter = MutableStateFlow<HiveTypeChoice?>(null)

    /** HT-08: the type the list is limited to; null for all. */
    val typeFilter: StateFlow<HiveTypeChoice?> = _typeFilter.asStateFlow()

    private val rows = combine(hives.observeAll(), colonies.observeAll(), colonies.observeOpenPlacements(), types.observeAll(), typeSettings.observeAll()) { hiveList, colonyList, open, ownTypes, changed ->
        HiveListItems.build(hiveList, colonyList, open, ownTypes.associate { it.meta.id to it.name }, changed)
    }.flowOn(computation).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val state: StateFlow<ScreenState<List<HiveListItem>>> =
        combine(rows.filterNotNull(), _query, _apiaryId, _typeFilter) { list, query, apiaryId, type ->
            list.filter { row ->
                (apiaryId == null || row.apiaryId == apiaryId) && row.matches(query) && (type == null || HiveTypes.matches(type, row.hive))
            }.map { it.item }.toScreenState()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScreenState.Loading)

    /** LO-06: the apiaries to filter by, in natural order. */
    val apiaries: StateFlow<List<Pair<UUID, String>>> = apiaries.observeAll()
        .map { list -> list.map { it.meta.id to it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    /** LO-06: while typing. */
    fun setQuery(query: String) {
        _query.value = query
    }

    /** LO-06: null shows all apiaries. */
    fun setApiary(apiaryId: UUID?) {
        _apiaryId.value = apiaryId
    }

    private val _selection = MutableStateFlow<List<UUID>>(emptyList())

    /** Hives picked for printing labels (QR-10), in the order they were picked. */
    val selection: StateFlow<List<UUID>> = _selection.asStateFlow()

    /** LF-19, LO-13: adds the active hives the list shows, with its search and filters, to the selection. */
    fun selectAllShown() {
        val query = _query.value
        val apiaryId = _apiaryId.value
        val type = _typeFilter.value
        val shown = rows.value.orEmpty().filter { row ->
            (apiaryId == null || row.apiaryId == apiaryId) && row.matches(query) && (type == null || HiveTypes.matches(type, row.hive))
        }.filter { !it.item.retired }.map { it.item.id }
        _selection.update { (it + shown).distinct() }
    }

    fun toggleSelection(id: UUID) = _selection.update { if (id in it) it - id else it + id }

    fun clearSelection() = _selection.update { emptyList() }

    private val _delete = MutableStateFlow<HiveListDelete?>(null)

    /** LF-21: the question or the message shown while deleting the selected hives; null otherwise. */
    val delete: StateFlow<HiveListDelete?> = _delete.asStateFlow()

    /** LF-21, HM-16: asks, or says how many of the selected hives hold a colony instead of deleting any. */
    fun requestDelete() {
        val selected = _selection.value.toSet()
        val occupied = rows.value.orEmpty().count { it.item.id in selected && it.item.colonyName != null }
        _delete.value = if (occupied > 0) HiveListDelete.Blocked(occupied) else HiveListDelete.Confirm(selected.size)
    }

    fun dismissDelete() {
        _delete.value = null
    }

    /** LF-21: deletes the selected hives, all or none. */
    fun confirmDelete() {
        val ids = _selection.value
        viewModelScope.launch {
            val result = hives.deleteAll(ids)
            if (result is WriteResult.Rejected) {
                // A colony moved in meanwhile (sync): say how many hives hold one now.
                requestDelete()
            } else {
                _delete.value = null
                clearSelection()
            }
        }
    }

    /** HT-03, HT-08: the types to filter by and to give the selected hives, "No type" last. */
    val typeChoices: StateFlow<List<HiveTypeChoice>> = combine(types.observeAll(), typeSettings.observeAll(), HiveTypes::choices)
        .stateIn(viewModelScope, SharingStarted.Eagerly, HiveTypes.choices(emptyList()))

    /** HT-08: null shows all types. */
    fun setTypeFilter(choice: HiveTypeChoice?) {
        _typeFilter.value = choice
    }

}

/** A row of the hive list with what it filters by (HM-13, HM-15, HM-34, LO-06). */
internal data class HiveRow(val apiaryId: UUID?, val number: String, val item: HiveListItem, val hive: Hive) {
    /** LO-06: the number or the name contains [query], ignoring case. */
    fun matches(query: String): Boolean =
        query.isBlank() || listOf(number, item.displayName).any { it.contains(query.trim(), ignoreCase = true) }
}

internal object HiveListItems {
    fun build(hives: List<Hive>, colonies: List<Colony>, open: List<ColonyPlacement>, ownTypeNames: Map<UUID, String> = emptyMap(), settings: List<HiveTypeSetting> = emptyList()): List<HiveRow> {
        val colonyNames = colonies.associate { it.meta.id to it.name }
        val shared = HiveNumbers.shared(hives)
        return hives.sortedWith(compareBy(NaturalOrder) { it.number.value }).map { hive ->
            HiveRow(hive.apiaryId, hive.number.value, HiveListItem(
                id = hive.meta.id,
                displayName = hive.displayName,
                number = hive.number.value.takeIf { it != hive.displayName },
                retired = hive.status == HiveStatus.RETIRED,
                colonyName = Placements.currentColony(hive.meta.id, open)?.let(colonyNames::get),
                sharedNumber = hive.meta.id in shared,
                type = HiveTypes.label(hive, ownTypeNames, settings),
            ), hive)
        }
    }
}
