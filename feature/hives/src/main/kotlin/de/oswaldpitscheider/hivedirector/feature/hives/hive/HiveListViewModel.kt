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
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
    apiaries: ApiaryRepository,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    private val _apiaryId = MutableStateFlow<UUID?>(null)

    /** LO-06: the search text and the apiary the list is limited to. */
    val query: StateFlow<String> = _query.asStateFlow()
    val apiaryId: StateFlow<UUID?> = _apiaryId.asStateFlow()

    private val rows = combine(hives.observeAll(), colonies.observeAll(), colonies.observeOpenPlacements()) { hiveList, colonyList, open ->
        HiveListItems.build(hiveList, colonyList, open)
    }.flowOn(computation).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val state: StateFlow<ScreenState<List<HiveListItem>>> =
        combine(rows.filterNotNull(), _query, _apiaryId) { list, query, apiaryId ->
            list.filter { row -> (apiaryId == null || row.apiaryId == apiaryId) && row.matches(query) }.map { it.item }.toScreenState()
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

    /** LO-13: adds all active hives of the apiary to the selection, in their natural order. */
    fun selectApiary(apiaryId: UUID) {
        val hivesThere = rows.value.orEmpty().filter { it.apiaryId == apiaryId && !it.item.retired }.map { it.item.id }
        _selection.update { (it + hivesThere).distinct() }
    }

    fun toggleSelection(id: UUID) = _selection.update { if (id in it) it - id else it + id }

    fun clearSelection() = _selection.update { emptyList() }
}

/** The rows of the hive list (HM-13, HM-15, HM-34). */
/** A row with what the list filters by (LO-06). */
internal data class HiveRow(val apiaryId: UUID?, val number: String, val item: HiveListItem) {
    /** LO-06: the number or the name contains [query], ignoring case. */
    fun matches(query: String): Boolean =
        query.isBlank() || listOf(number, item.displayName).any { it.contains(query.trim(), ignoreCase = true) }
}

internal object HiveListItems {
    fun build(hives: List<Hive>, colonies: List<Colony>, open: List<ColonyPlacement>): List<HiveRow> {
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
            ))
        }
    }
}
