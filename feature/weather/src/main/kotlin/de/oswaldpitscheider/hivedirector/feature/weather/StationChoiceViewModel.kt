package de.oswaldpitscheider.hivedirector.feature.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStations
import de.oswaldpitscheider.hivedirector.core.model.weather.StationList
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStations
import de.oswaldpitscheider.hivedirector.core.model.weather.name
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale
import javax.inject.Inject

/** The language of the app ("de", "it", "en") for the names of the stations (GD-07). */
fun interface WeatherLanguage {
    fun code(): String

    companion object {
        val DEVICE = WeatherLanguage { Locale.getDefault().language }
    }
}

/** A station in the list; [kilometres] only in the section "Near your apiaries". */
data class StationRow(val code: String, val name: String, val chosen: Boolean, val kilometres: Int? = null)

/** GD-07: the three nearest stations of an apiary with coordinates. The name stays on the screen. */
data class NearApiary(val apiaryName: String, val stations: List<StationRow>)

/** What the screen says about the list of stations (GD-09). */
sealed interface ListNote {
    data object None : ListNote

    /** No list and no connection. */
    data object NoConnectionNoList : ListNote

    /** No list and another failure. */
    data object FailedNoList : ListNote

    /** A list from [fetchedAt] that could not be renewed. */
    data class OldList(val fetchedAt: Instant?) : ListNote
}

data class StationChoiceState(
    val loading: Boolean = true,
    val query: String = "",
    val stations: List<StationRow> = emptyList(),
    val near: List<NearApiary> = emptyList(),
    val note: ListNote = ListNote.None,
    /** GD-08: 5 stations are chosen. */
    val atLimit: Boolean = false,
)

/** GD-07 to GD-09: the list of stations to choose from. */
@HiltViewModel
class StationChoiceViewModel @Inject constructor(
    private val downloader: WeatherDownloader,
    private val settings: SettingsRepository,
    apiaries: ApiaryRepository,
    private val language: WeatherLanguage,
) : ViewModel() {
    private val list = MutableStateFlow<StationList?>(null)
    private val query = MutableStateFlow("")

    val state: StateFlow<StationChoiceState> = combine(list, query, settings.chosenWeatherStations, apiaries.observeAll()) { list, query, chosen, apiaries ->
        build(list, query, chosen, apiaries)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StationChoiceState())

    init {
        load(force = false)
    }

    /** GD-09: fetches the list again, e.g. after "Try again". */
    fun reload() = load(force = true)

    fun search(text: String) = query.update { text }

    /** GD-08: adds the station, up to 5, never twice. */
    fun choose(code: String) {
        val station = list.value?.stations?.firstOrNull { it.code == code } ?: return
        viewModelScope.launch {
            val chosen = settings.chosenWeatherStations.first()
            ChosenStations.add(chosen, ChosenStation(code, station.name(language.code())))
                ?.let { settings.setChosenWeatherStations(it) }
        }
    }

    private fun load(force: Boolean) {
        viewModelScope.launch { list.value = downloader.stations(force) }
    }

    private fun build(list: StationList?, query: String, chosen: List<ChosenStation>, apiaries: List<Apiary>): StationChoiceState {
        if (list == null) return StationChoiceState(loading = true, query = query)
        val lang = language.code()
        val codes = chosen.map { it.code }.toSet()
        fun row(station: WeatherStation, km: Int? = null) =
            StationRow(station.code, station.name(lang), station.code in codes, km)
        val needle = query.trim().lowercase()
        val rows = list.stations.map { row(it) }.sortedBy { it.name.lowercase() }
            .filter { needle.isEmpty() || it.name.lowercase().contains(needle) }
        val near = if (needle.isNotEmpty()) {
            emptyList()
        } else {
            apiaries.mapNotNull { apiary ->
                val lat = apiary.latitude
                val lon = apiary.longitude
                if (lat == null || lon == null) {
                    null
                } else {
                    NearApiary(apiary.name, WeatherStations.nearest(list.stations, lat, lon).map { row(it.station, it.kilometres) })
                }
            }.filter { it.stations.isNotEmpty() }
        }
        val failure = list.failure
        val note = when {
            failure == null -> ListNote.None
            list.stations.isEmpty() -> if (failure is WeatherResult.NoConnection) ListNote.NoConnectionNoList else ListNote.FailedNoList
            else -> ListNote.OldList(list.fetchedAt)
        }
        return StationChoiceState(false, query, rows, near, note, atLimit = chosen.size >= ChosenStation.MAX)
    }
}
