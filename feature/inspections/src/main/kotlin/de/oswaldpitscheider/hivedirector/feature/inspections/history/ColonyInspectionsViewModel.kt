package de.oswaldpitscheider.hivedirector.feature.inspections.history

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingTraits
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueDateCalculator
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonTraits
import de.oswaldpitscheider.hivedirector.core.model.calculation.RECENT_ENTRIES
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryOnDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** One inspection in the colony's history with its key values (IN-10). */
data class InspectionRow(
    val id: UUID,
    val date: LocalDate,
    val strength: Int?,
    val foodStores: Int?,
    val broodFrames: Int?,
    val queenSeen: Boolean?,
    val queenCells: QueenCells?,
    val queenlessSuspected: Boolean?,
    /** WA-02: who inspected; null when not recorded. */
    val personName: String? = null,
    /** WA-14: where the colony's hive stood that day; null when unknown. */
    val apiaryName: String? = null,
    /** PH-05 */
    val photoCount: Int = 0,
    /** IN-15 */
    val combChanges: CombChanges = CombChanges.NONE,
)

data class ColonyInspectionsState(
    val loading: Boolean = true,
    /** IN-12, RM-01–04: calculated from the current inspections; null if the colony gets none. */
    val nextDue: LocalDate? = null,
    val overdue: Boolean = false,
    /** Newest first (IN-10). */
    val rows: List<InspectionRow> = emptyList(),
    /** HM-41: older inspections are left out; "Show all" opens the colony history. */
    val more: Boolean = false,
    /** BT-04, BT-05: the traits of the year with recordings, or null without any. */
    val traits: SeasonTraits? = null,
)

/** The inspection section of the colony detail: next due date and history. */
@HiltViewModel(assistedFactory = ColonyInspectionsViewModel.Factory::class)
class ColonyInspectionsViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    inspections: InspectionRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    settings: SettingsRepository,
    photos: AttachmentRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyInspectionsViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    // Eagerly: the section stays current while the colony detail is on the back stack, e.g. after an edit.
    val state: StateFlow<ColonyInspectionsState> = combine(
        colonies.observe(colonyId),
        colonies.observePlacements(colonyId),
        inspections.observeOfColony(colonyId),
        settings.seasonIntervals,
        combine(persons.observeAll(), ApiaryOnDate.observe(colonies.observePlacements(colonyId), hives.observeAllStays(), apiaries.observeAll()), photos.observePhotoCounts(), ::Triple),
    ) { colony, placements, list, seasons, (people, apiaryOn, photoCounts) ->
        val names = people.associate { it.meta.id to it.name }
        // IN-12: every save, edit or delete changes the inspections, so the due date is calculated anew.
        val nextDue = colony?.let { DueDateCalculator.nextInspectionDue(it, list, placements, seasons, today) }
        ColonyInspectionsState(
            loading = false,
            nextDue = nextDue,
            overdue = nextDue != null && nextDue < today,
            rows = list.sortedByDescending { it.date }.take(RECENT_ENTRIES).map { it.toRow(it.personId?.let(names::get), apiaryOn.of(colonyId, it.date), photoCounts[it.meta.id] ?: 0) },
            more = list.size > RECENT_ENTRIES,
            traits = BreedingTraits.latest(colonyId, today, list),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyInspectionsState())
}

internal fun Inspection.toRow(personName: String?, apiaryName: String?, photoCount: Int = 0) = InspectionRow(
    id = meta.id,
    date = date,
    strength = strength?.value,
    foodStores = foodStores?.value,
    broodFrames = broodFrames,
    queenSeen = queenSeen,
    queenCells = queenCells,
    queenlessSuspected = queenlessSuspected,
    personName = personName,
    apiaryName = apiaryName,
    photoCount = photoCount,
    combChanges = combChanges,
)
