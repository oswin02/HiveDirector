package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.toScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.STOP_TIMEOUT_MS
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** AC-08: the contacts that have apiaries, by name, and the one the overview is limited to. */
data class ContactFilterState(val options: List<Pair<UUID, String>> = emptyList(), val selected: UUID? = null)

/** LO-04: the apiary overview; LO-05: whether "Apiaries" starts with it or with the colony list; AC-08: filtered by contact. */
@HiltViewModel
class ApiaryOverviewViewModel @Inject constructor(
    apiaries: ApiaryRepository,
    contacts: ContactRepository,
    hives: HiveRepository,
    colonies: ColonyRepository,
    inspections: InspectionRepository,
    treatments: TreatmentRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {
    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val records = combine(apiaries.observeAll(), hives.observeAll(), colonies.observeAll(), colonies.observeAllPlacements()) { a, h, c, p ->
        Records(a, h, c, p)
    }

    private val selectedContact = MutableStateFlow<UUID?>(null)

    private val items = combine(records, inspections.observeLatestPerColony(), treatments.observeAll(), settings.seasonIntervals) { r, inspectionList, treatmentList, seasons ->
        ApiaryOverviewItems.build(r.apiaries, r.hives, r.colonies, r.placements, inspectionList, treatmentList, seasons, today)
    }.flowOn(computation)

    val state: StateFlow<ScreenState<List<ApiaryOverviewItem>>> =
        combine(items, selectedContact) { list, contact ->
            (if (contact == null) list else list.filter { it.contactId == contact }).toScreenState()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScreenState.Loading)

    val contactFilter: StateFlow<ContactFilterState> =
        combine(contacts.observeAll(), selectedContact) { all, selected ->
            ContactFilterState(all.filter { it.apiaryCount > 0 }.map { it.contact.meta.id to it.contact.name }, selected)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ContactFilterState())

    /** AC-08: null shows all apiaries. */
    fun filterByContact(id: UUID?) {
        selectedContact.value = id
    }

    private data class Records(
        val apiaries: List<Apiary>,
        val hives: List<Hive>,
        val colonies: List<Colony>,
        val placements: List<ColonyPlacement>,
    )
}
