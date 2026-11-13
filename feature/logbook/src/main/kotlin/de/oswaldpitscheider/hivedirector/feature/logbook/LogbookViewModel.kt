package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.TripTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TripRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** The file formats of the export (VL-08). */
enum class TripFormat { CSV, PDF }

/** VL-06: whose trips the list shows. */
sealed interface PersonFilter {
    /** The trips of this device's person; everything while the device has none. */
    data object Mine : PersonFilter

    data object All : PersonFilter

    data class One(val person: UUID) : PersonFilter
}

/** One line of the list: a trip with the names it refers to. */
data class TripRow(val trip: Trip, val vehicleName: String?, val personName: String?, val from: String?, val to: String?)

data class LogbookState(
    val loading: Boolean = true,
    val year: Int = 2000,
    val canGoNext: Boolean = false,
    val rows: List<TripRow> = emptyList(),
    val totals: TripTotals = TripTotals.of(emptyList()),
    val vehicleNames: Map<UUID, String> = emptyMap(),
    val personNames: Map<UUID, String> = emptyMap(),
    /** VL-06: the vehicles of the filter, all of them while no trip names others. */
    val vehicleOptions: List<Pair<UUID, String>> = emptyList(),
    val vehicleFilter: UUID? = null,
    /** VL-06: empty unless trips of several persons are on the device. */
    val personOptions: List<Pair<UUID, String>> = emptyList(),
    val personFilter: PersonFilter = PersonFilter.Mine,
    /** VL-01: trips need a vehicle. */
    val hasVehicles: Boolean = false,
    /** VL-08: the file is ready to be shared, or could not be made. */
    val shareAddress: String? = null,
    val exportFailed: Boolean = false,
)

/** The trips of a year with totals, filters and the export (VL-06, VL-08, VL-09). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LogbookViewModel @Inject constructor(
    trips: TripRepository,
    vehicles: VehicleRepository,
    persons: PersonRepository,
    apiaries: ApiaryRepository,
    settings: SettingsRepository,
    private val exporter: TripExporter,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val thisYear = clock.now().atZone(zones.zone()).toLocalDate().year

    private data class View(val year: Int, val vehicle: UUID?, val person: PersonFilter)

    private val view = MutableStateFlow(View(thisYear, null, PersonFilter.Mine))
    private val share = MutableStateFlow<String?>(null)
    private val failed = MutableStateFlow(false)

    private val period = view.flatMapLatest { v -> trips.observeBetween(LocalDate.of(v.year, 1, 1), LocalDate.of(v.year, 12, 31)) }

    private val names = combine(vehicles.observeAll(), persons.observeAll(), apiaries.observeAll()) { cars, people, places ->
        Names(cars.associate { it.meta.id to it.name }, people.associate { it.meta.id to it.name }, places.associate { it.meta.id to it.name }, cars.isNotEmpty())
    }

    private class Names(val vehicles: Map<UUID, String>, val persons: Map<UUID, String>, val apiaries: Map<UUID, String>, val hasVehicles: Boolean)

    private val transfer = combine(share, failed) { address, fail -> address to fail }

    val state: StateFlow<LogbookState> = combine(view, period, names, transfer, settings.myPerson) { v, list, n, (address, fail), me ->
        val visible = list.filter { trip ->
            (v.vehicle == null || trip.vehicleId == v.vehicle) && when (val filter = v.person) {
                PersonFilter.All -> true
                is PersonFilter.One -> trip.personId == filter.person
                PersonFilter.Mine -> me == null || trip.personId == me
            }
        }
        val rows = visible.map { trip ->
            TripRow(
                trip = trip,
                vehicleName = n.vehicles[trip.vehicleId],
                personName = n.persons[trip.personId],
                from = trip.fromApiaryId?.let(n.apiaries::get) ?: trip.fromText,
                to = trip.toApiaryId?.let(n.apiaries::get) ?: trip.toText,
            )
        }
        val withTrips = list.map { it.personId }.toSet()
        LogbookState(
            loading = false,
            year = v.year,
            canGoNext = v.year < thisYear,
            rows = rows,
            totals = TripTotals.of(visible),
            vehicleNames = n.vehicles,
            personNames = n.persons,
            vehicleOptions = n.vehicles.entries.sortedWith(compareBy(NaturalOrder) { it.value }).map { it.key to it.value },
            vehicleFilter = v.vehicle,
            personOptions = if (withTrips.size < 2) emptyList() else n.persons.filterKeys { it in withTrips }.entries.sortedWith(compareBy(NaturalOrder) { it.value }).map { it.key to it.value },
            personFilter = v.person,
            hasVehicles = n.hasVehicles,
            shareAddress = address,
            exportFailed = fail,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LogbookState())

    fun previous() = view.update { it.copy(year = it.year - 1) }

    fun next() = view.update { if (it.year < thisYear) it.copy(year = it.year + 1) else it }

    fun filterVehicle(id: UUID?) = view.update { it.copy(vehicle = id) }

    fun filter(filter: PersonFilter) = view.update { it.copy(person = filter) }

    /** VL-08: the trips shown, as a file to share. */
    fun export(format: TripFormat) {
        viewModelScope.launch {
            val address = exporter.export(state.value.rows.map { it.trip }, view.value.year, format)
            failed.value = address == null
            share.value = address
        }
    }

    fun shared() {
        share.value = null
        failed.value = false
    }
}

/** Makes the file of some trips for sharing (VL-08). */
interface TripExporter {
    /** The address of the file in the app's cache, or null when it could not be made. */
    suspend fun export(trips: List<Trip>, year: Int, format: TripFormat): String?
}
