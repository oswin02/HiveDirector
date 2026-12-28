package de.oswaldpitscheider.hivedirector.feature.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BloomEstimate
import de.oswaldpitscheider.hivedirector.core.model.BloomGuide
import de.oswaldpitscheider.hivedirector.core.model.BloomGuideValue
import de.oswaldpitscheider.hivedirector.core.model.BloomPlant
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.CoursePoint
import de.oswaldpitscheider.hivedirector.core.model.GrowingDegreeSum
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStations
import de.oswaldpitscheider.hivedirector.core.model.weather.FetchOutcome
import de.oswaldpitscheider.hivedirector.core.model.weather.FetchProgress
import de.oswaldpitscheider.hivedirector.core.model.weather.RemovedStation
import de.oswaldpitscheider.hivedirector.core.model.weather.StationElevations
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import de.oswaldpitscheider.hivedirector.core.model.weather.YearSlots
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

/** Why the fetching stopped (GD-12): without a connection, or refused or not answered. */
enum class PauseReason { NO_CONNECTION, LATER }

data class Pause(val reason: PauseReason, val year: Int)

/** The current year of a station is being fetched (GD-10); [progress] is null until the first step has arrived. */
data class Loading(val progress: FetchProgress?)

/** The comparison with last year (GD-14). */
sealed interface Compare {
    /** Last year is not complete on the device; the button "Compare with last year" is shown. */
    data object Available : Compare

    data class Loading(val progress: FetchProgress?) : Compare

    data object Loaded : Compare
}

/** The card of a chosen station (GD-17). The sum is null until a first day has arrived. */
data class StationCard(
    val code: String,
    val name: String,
    val sum: Double?,
    /** The last day the sum counts. */
    val asOf: LocalDate?,
    /** The last guide value reached (GD-17, GD-22), null before the first. */
    val currentBloom: CardBloom?,
    /** The next guide value with what is to go, null once all are reached. */
    val nextBloom: CardBloom?,
    val daysWithoutData: Int,
    val loading: Loading?,
    val pause: Pause?,
    val compare: Compare,
)

/** One line of the course (GD-18): the sums by slot of the year ([YearSlots]); null where there is no day. */
data class YearSeries(val year: Int, val values: List<Double?>, val current: Boolean)

/** The tapped day (GD-18); [earlier] holds the sums of earlier years on the same day. */
data class DayDetail(val date: LocalDate, val dailyMean: Double?, val sum: Double, val earlier: List<Pair<Int, Double>>)

/**
 * A guide value for a bloom (GD-23): the day this year's sum reached it, or how much is to go and, when earlier years
 * on the device allow it, the [estimate] of the day (GD-24 to GD-28).
 */
data class BloomStatus(
    val plant: BloomPlant,
    val value: Double,
    val reachedOn: LocalDate?,
    val toGo: Double?,
    val estimate: BloomEstimate? = null,
    /** GD-29: the value is derived, not published. */
    val approximate: Boolean = false,
)

/** The bloom on a card (GD-17): the [plants] that share one guide value, in the order of the list. */
data class CardBloom(val plants: List<BloomPlant>, val reachedOn: LocalDate?, val toGo: Double?, val estimate: BloomEstimate?)

data class Course(
    val code: String,
    val name: String,
    val year: Int,
    val series: List<YearSeries>,
    val selectedSlot: Int?,
    val detail: DayDetail?,
    val bloom: List<BloomStatus>,
)

data class WeatherState(
    /** False until the chosen stations are read. */
    val loaded: Boolean = false,
    val cards: List<StationCard> = emptyList(),
    val course: Course? = null,
)

/**
 * GD-06, GD-10 to GD-14, GD-17, GD-18: the chosen stations with their sum, the fetching in steps and the course over the
 * year. Fetching starts when the screen opens ([open]) and stops when it is left ([stop], GD-11); the requests of all
 * stations and years go one after the other.
 */
@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val downloader: WeatherDownloader,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    private val _state = MutableStateFlow(WeatherState())
    val state: StateFlow<WeatherState> = _state.asStateFlow()

    private var chosen: List<ChosenStation> = emptyList()
    private var lastRemoved: RemovedStation? = null
    private var cache: WeatherCache = WeatherCache.EMPTY
    private var opened = false
    private var selectedCode: String? = null
    private var selectedSlot: Int? = null

    private val loading = mutableMapOf<String, Loading>()
    private val comparing = mutableMapOf<String, Compare.Loading>()
    private val pauses = mutableMapOf<String, Pause>()

    private var fetchJob: Job? = null
    private val singleJobs = mutableListOf<Job>()

    /** One request after the other across all stations and years (GD-10). */
    private val fetchLock = Mutex()
    private val cacheLock = Mutex()

    init {
        viewModelScope.launch {
            settings.chosenWeatherStations.collect { list ->
                chosen = list
                if (selectedCode != null && list.none { it.code == selectedCode }) selectedCode = null
                reload(loaded = true)
                if (opened) startFetch(force = false)
            }
        }
    }

    /** GD-13: the screen is shown; fetches what is missing, at most once an hour. */
    fun open() {
        opened = true
        startFetch(force = false)
    }

    /** GD-11: the screen is left; the fetching stops and what has arrived stays. */
    fun stop() {
        opened = false
        fetchJob?.cancel()
        singleJobs.forEach { it.cancel() }
        singleJobs.clear()
    }

    /** GD-13: pulling down fetches the days after the last one held at once. */
    fun refresh() = startFetch(force = true)

    /** GD-12: "Try again" continues what stopped, the year that was paused. */
    fun retry(code: String) {
        val year = pauses[code]?.year ?: today().year
        launchSingle(code, year, force = true)
    }

    /** GD-14: loads last year of the station on request. */
    fun compareWithLastYear(code: String) = launchSingle(code, today().year - 1, force = false)

    /** GD-08: removes a station from the choice. */
    fun remove(code: String) {
        val removal = ChosenStations.remove(chosen, code) ?: return
        lastRemoved = removal.removed
        viewModelScope.launch { settings.setChosenWeatherStations(removal.chosen) }
    }

    /** GD-08: "Undo" puts the station removed last back at its place; a second call does nothing. */
    fun undoRemove() {
        val removed = lastRemoved ?: return
        lastRemoved = null
        val restored = ChosenStations.restore(chosen, removed) ?: return
        viewModelScope.launch { settings.setChosenWeatherStations(restored) }
    }

    /** GD-18: opens the course of a station, or closes it with null. */
    fun select(code: String?) {
        selectedCode = code
        selectedSlot = null
        publish()
    }

    fun selectSlot(slot: Int?) {
        selectedSlot = slot
        publish()
    }

    private fun today(): LocalDate = clock.now().atZone(WeatherSource.ZONE).toLocalDate()

    private fun startFetch(force: Boolean) {
        if (fetchJob?.isActive == true) return
        // Lazy, so the job is known before its first line runs and [stop] can always cancel it.
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val done = mutableSetOf<String>()
            while (true) {
                val next = chosen.firstOrNull { it.code !in done } ?: break
                done += next.code
                fetch(next.code, today().year, force)
            }
        }
        fetchJob = job
        job.start()
    }

    private fun launchSingle(code: String, year: Int, force: Boolean) {
        singleJobs.removeAll { !it.isActive }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) { fetch(code, year, force) }
        singleJobs += job
        job.start()
    }

    private suspend fun fetch(code: String, year: Int, force: Boolean) {
        fetchLock.withLock {
            val current = year == today().year
            if (current) loading[code] = Loading(null) else comparing[code] = Compare.Loading(null)
            publish()
            try {
                val outcome = downloader.fetch(code, year, force) { progress ->
                    if (current) loading[code] = Loading(progress) else comparing[code] = Compare.Loading(progress)
                    viewModelScope.launch { reload() }
                }
                if (outcome is FetchOutcome.Paused) {
                    pauses[code] = Pause(outcome.failure.toReason(), year)
                } else {
                    pauses.remove(code)
                }
            } finally {
                loading.remove(code)
                comparing.remove(code)
                withContext(NonCancellable) { reload() }
            }
        }
    }

    private fun WeatherResult.Failure.toReason() =
        if (this is WeatherResult.NoConnection) PauseReason.NO_CONNECTION else PauseReason.LATER

    private suspend fun reload(loaded: Boolean = false) {
        cacheLock.withLock { cache = downloader.cache() }
        publish(loaded)
    }

    private fun publish(loaded: Boolean = false) {
        val today = today()
        val year = today.year
        val cards = chosen.map { card(it, year, today) }
        val course = selectedCode?.let { code -> chosen.firstOrNull { it.code == code }?.let { course(it, year) } }
        _state.update { it.copy(loaded = it.loaded || loaded, cards = cards, course = course) }
    }

    private fun card(station: ChosenStation, year: Int, today: LocalDate): StationCard {
        val held = cache.year(station.code, year)
        val through = held.fetchedThrough
        val result = cache.heldSum(station.code, year)
        val lastYear = cache.year(station.code, year - 1).fetchedThrough
        val compare = comparing[station.code]
            ?: if (lastYear != null && !lastYear.isBefore(LocalDate.of(year - 1, 12, 31))) Compare.Loaded else Compare.Available
        val onCard = BloomGuide.VALUES.filter { it.onCard }
        val bloom = bloomOf(onCard, GrowingDegreeSum.course(year, held.means, through), earlierCourses(station.code, year))
        return StationCard(
            code = station.code,
            name = station.name,
            sum = result?.sum,
            asOf = result?.lastDay,
            currentBloom = bloom.lastOrNull { it.reachedOn != null }?.let { cardBloom(it, bloom) },
            nextBloom = bloom.firstOrNull { it.reachedOn == null }?.let { cardBloom(it, bloom) },
            daysWithoutData = result?.daysWithoutData ?: 0,
            loading = loading[station.code],
            pause = pauses[station.code],
            compare = compare,
        )
    }

    /** GD-17: [status] with every plant of [bloom] that shares its guide value. */
    private fun cardBloom(status: BloomStatus, bloom: List<BloomStatus>) =
        CardBloom(bloom.filter { it.value == status.value }.map { it.plant }, status.reachedOn, status.toGo, status.estimate)

    private fun course(station: ChosenStation, year: Int): Course {
        val years = (year downTo year - WeatherCache.KEPT_YEARS + 1).mapNotNull { y ->
            val held = cache.year(station.code, y)
            val points = GrowingDegreeSum.course(y, held.means, held.fetchedThrough)
            if (points.isEmpty()) {
                null
            } else {
                val values = MutableList<Double?>(YearSlots.COUNT) { null }
                points.forEach { values[YearSlots.slotOf(it.date)] = it.sum }
                YearSeries(y, values, current = y == year) to points
            }
        }
        val slot = selectedSlot
        val currentPoints = years.firstOrNull { it.first.current }?.second.orEmpty()
        val detail = slot?.let { s ->
            YearSlots.dateOf(year, s)?.let { date ->
                currentPoints.firstOrNull { it.date == date }?.let { point ->
                    DayDetail(
                        date = date,
                        dailyMean = point.dailyMean,
                        sum = point.sum,
                        earlier = years.map { it.first }.filterNot { it.current }.mapNotNull { e -> e.values[s]?.let { e.year to it } },
                    )
                }
            }
        }
        val guide = BloomGuide.valuesAt(StationElevations.of(station.code))
        val bloom = bloomOf(guide, currentPoints, earlierCourses(station.code, year))
        return Course(station.code, station.name, year, years.map { it.first }, slot, detail, bloom)
    }

    /** The courses of the earlier years held for the estimate (GD-25); years without a day are left out. */
    private fun earlierCourses(code: String, year: Int): List<List<CoursePoint>> =
        (year - 1 downTo year - WeatherCache.KEPT_YEARS + 1).map { y ->
            val held = cache.year(code, y)
            GrowingDegreeSum.course(y, held.means, held.fetchedThrough)
        }.filter { it.isNotEmpty() }

    /**
     * The values of [guide] with the day [points] (this year's course) reached them or how much is to go, and the estimate
     * from the [earlier] years (GD-22 to GD-24, GD-28).
     */
    private fun bloomOf(
        guide: List<BloomGuideValue>,
        points: List<CoursePoint>,
        earlier: List<List<CoursePoint>>,
    ): List<BloomStatus> {
        val reachedOn = BloomGuide.reachedOn(points)
        val estimates = BloomGuide.estimate(points, earlier)
        val sumNow = points.lastOrNull()?.sum ?: 0.0
        return guide.map { entry ->
            val day = reachedOn[entry.plant]
            BloomStatus(
                entry.plant,
                entry.value,
                day,
                toGo = if (day == null) entry.value - sumNow else null,
                estimate = estimates[entry.plant],
                approximate = entry.approximate,
            )
        }
    }
}
