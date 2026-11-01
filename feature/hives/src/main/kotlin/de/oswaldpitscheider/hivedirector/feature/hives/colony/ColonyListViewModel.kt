package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyGlances
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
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
    /** HM-23, LF-03: the queen year for the badge, or null. */
    val queenYear: Int?,
    /** LF-04: how long ago the latest inspection was. */
    val inspectionAge: InspectionAge = InspectionAge(InspectionAge.Unit.NONE, 0),
    /** LF-04: strength 1–5 of the latest inspection, or null when not assessed. */
    val strength: Int? = null,
    /** LF-05: withdrawal period and due inspection. */
    val notes: List<ColonyNote> = emptyList(),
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
    inspections: InspectionRepository,
    treatments: TreatmentRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val filter = MutableStateFlow(ColonyFilter.ACTIVE)

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val records = combine(
        colonies.observeAll(),
        colonies.observeAllPlacements(),
        hives.observeAll(),
        apiaries.observeAll(),
    ) { colonyList, placements, hiveList, apiaryList -> Records(colonyList, placements, hiveList, apiaryList) }

    private val groups = combine(
        records,
        inspections.observeAll(),
        treatments.observeAll(),
        settings.seasonIntervals,
    ) { records, inspectionList, treatmentList, seasons ->
        val hivesById = records.hives.associateBy { it.meta.id }
        val apiaryNames = records.apiaries.associate { it.meta.id to it.name }
        val open = records.placements.filter { it.to == null }
        records.colonies.map { colony ->
            val hive = Placements.currentHive(colony.meta.id, open)?.let(hivesById::get)
            val apiaryName = hive?.apiaryId?.let(apiaryNames::get)
            val glance = ColonyGlances.of(colony, inspectionList, records.placements, treatmentList, seasons, today)
            apiaryName to ColonyListItem(
                id = colony.meta.id,
                name = colony.name,
                hiveName = hive?.displayName,
                status = colony.status,
                queenYear = colony.queenYear,
                inspectionAge = InspectionAge.of(glance.latestInspection, today),
                strength = glance.latestStrength,
                notes = ColonyNote.of(glance, colony.status, today),
            )
        }
    }

    private data class Records(
        val colonies: List<Colony>,
        val placements: List<ColonyPlacement>,
        val hives: List<Hive>,
        val apiaries: List<Apiary>,
    )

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
