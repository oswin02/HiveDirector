package de.oswaldpitscheider.hivedirector.feature.time

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.TimeTotals
import de.oswaldpitscheider.hivedirector.core.model.calculation.TimerRules
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

/** TT-04: whose entries the list shows. */
sealed interface PersonFilter {
    /** The entries of this device's person; everything while the device has none (TT-04). */
    data object Mine : PersonFilter

    data object All : PersonFilter

    data class One(val person: UUID) : PersonFilter
}

/** One line of the list: an entry with the names it refers to. */
data class TimeRow(val entry: TimeEntry, val personName: String?, val subject: String?)

/** TT-03: what a stopped timer hands to the form of the entry; no minutes when it ran longer than 24 hours. */
data class TimerPrefill(val minutes: Int?, val activity: ActivityType, val apiaryId: UUID?)

data class TimeState(
    val loading: Boolean = true,
    val byYear: Boolean = false,
    val month: YearMonth = YearMonth.of(2000, 1),
    val year: Int = 2000,
    val canGoNext: Boolean = false,
    val rows: List<TimeRow> = emptyList(),
    val totals: TimeTotals = TimeTotals.of(emptyList()),
    val filter: PersonFilter = PersonFilter.Mine,
    /** TT-04: empty unless entries of several persons are on the device. */
    val personOptions: List<Pair<UUID, String>> = emptyList(),
    /** TT-01: entries are for this device's person; without one nothing can be added. */
    val thisIsMeMissing: Boolean = false,
    /** TT-03: the apiaries the timer can be started for. */
    val apiaryOptions: List<Pair<UUID, String>> = emptyList(),
    /** TT-03 */
    val timer: RunningTimer? = null,
    val stopped: TimerPrefill? = null,
    /** TT-07: the CSV is ready to be shared, or could not be made. */
    val shareAddress: String? = null,
    val exportFailed: Boolean = false,
    /** TT-08 */
    val noticeVisible: Boolean = false,
) {
    val canAdd: Boolean get() = !thisIsMeMissing
}

/** The working time of a month or a year, with totals, the timer and the CSV export (TT-03 to TT-08). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TimeViewModel @Inject constructor(
    private val entries: TimeEntryRepository,
    persons: PersonRepository,
    apiaries: ApiaryRepository,
    colonies: ColonyRepository,
    private val settings: SettingsRepository,
    private val exporter: TimeExporter,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {

    private val thisMonth = YearMonth.from(clock.now().atZone(zones.zone()).toLocalDate())

    private data class View(val byYear: Boolean, val month: YearMonth, val filter: PersonFilter)

    private val view = MutableStateFlow(View(byYear = false, month = thisMonth, filter = PersonFilter.Mine))
    private val stopped = MutableStateFlow<TimerPrefill?>(null)
    private val share = MutableStateFlow<String?>(null)
    private val failed = MutableStateFlow(false)

    /** The entries of the period, before the filter by person. */
    private val period = view.flatMapLatest { v ->
        val from = if (v.byYear) LocalDate.of(v.month.year, 1, 1) else v.month.atDay(1)
        val to = if (v.byYear) LocalDate.of(v.month.year, 12, 31) else v.month.atEndOfMonth()
        entries.observeBetween(from, to)
    }

    private val apiaryList = apiaries.observeAll()

    private val names = combine(persons.observeAll(), apiaryList, colonies.observeDisplayNames()) { people, places, colonyNames ->
        Triple(people.associate { it.meta.id to it.name }, places.associate { it.meta.id to it.name }, colonyNames)
    }

    private val shown = combine(view, period, settings.myPerson, names) { v, list, me, (people, places, colonyNames) ->
        val visible = when (val filter = v.filter) {
            PersonFilter.All -> list
            is PersonFilter.One -> list.filter { it.personId == filter.person }
            PersonFilter.Mine -> if (me == null) list else list.filter { it.personId == me }
        }
        val rows = visible.map { entry ->
            TimeRow(entry, people[entry.personId], entry.apiaryId?.let(places::get) ?: entry.colonyId?.let(colonyNames::get))
        }
        Shown(v, me, rows)
    }

    private data class Shown(val view: View, val me: UUID?, val rows: List<TimeRow>)

    private val options = combine(entries.observePersons(), persons.observeAll()) { withEntries, people ->
        if (withEntries.size < 2) {
            emptyList()
        } else {
            people.filter { it.meta.id in withEntries }.sortedWith(compareBy(NaturalOrder) { it.name }).map { it.meta.id to it.name }
        }
    }

    private val timerParts = combine(settings.runningTimer, stopped, share, failed) { timer, stop, address, fail -> TimerParts(timer, stop, address, fail) }

    private data class TimerParts(val timer: RunningTimer?, val stopped: TimerPrefill?, val share: String?, val failed: Boolean)

    val state: StateFlow<TimeState> = combine(shown, options, timerParts, settings.timeNoticeSeen, apiaryList) { s, personOptions, t, noticeSeen, places ->
        TimeState(
            loading = false,
            byYear = s.view.byYear,
            month = s.view.month,
            year = s.view.month.year,
            canGoNext = if (s.view.byYear) s.view.month.year < thisMonth.year else s.view.month < thisMonth,
            rows = s.rows,
            totals = TimeTotals.of(s.rows.map { it.entry }),
            filter = s.view.filter,
            personOptions = personOptions,
            thisIsMeMissing = s.me == null,
            apiaryOptions = places.map { it.meta.id to it.name },
            timer = t.timer,
            stopped = t.stopped,
            shareAddress = t.share,
            exportFailed = t.failed,
            noticeVisible = !noticeSeen,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TimeState())

    fun previous() = step(-1)

    fun next() = step(+1)

    private fun step(by: Long) = view.update { v -> v.copy(month = if (v.byYear) v.month.plusYears(by) else v.month.plusMonths(by)) }

    fun showYear(byYear: Boolean) = view.update { it.copy(byYear = byYear) }

    fun filter(filter: PersonFilter) = view.update { it.copy(filter = filter) }

    /** TT-03: only one timer runs per device. */
    fun startTimer(activity: ActivityType, apiaryId: UUID?) {
        viewModelScope.launch {
            if (settings.runningTimer.first() == null) settings.setRunningTimer(RunningTimer(clock.now(), activity, apiaryId))
        }
    }

    /** TT-03: the timer ends; its time goes to the form of an entry, which can still be changed or dropped. */
    fun stopTimer() {
        viewModelScope.launch {
            val timer = settings.runningTimer.first() ?: return@launch
            settings.setRunningTimer(null)
            stopped.value = TimerPrefill(TimerRules.minutes(timer, clock.now()), timer.activity, timer.apiaryId)
        }
    }

    fun prefillHandled() {
        stopped.value = null
    }

    /** TT-07: the entries shown, for the month or the year, as a CSV file to share. */
    fun export() {
        viewModelScope.launch {
            val v = view.value
            val list = state.value.rows.map { it.entry }
            val name = if (v.byYear) "hours-${v.month.year}" else "hours-${v.month}"
            val address = exporter.export(list, name)
            failed.value = address == null
            share.value = address
        }
    }

    fun shared() {
        share.value = null
        failed.value = false
    }

    /** TT-08 */
    fun dismissNotice() {
        viewModelScope.launch { settings.setTimeNoticeSeen() }
    }
}

/** Makes the CSV file of some entries (TT-07). */
interface TimeExporter {
    /** The address of the CSV in the app's cache, or null when it could not be made. [name] is the file name without ending. */
    suspend fun export(entries: List<TimeEntry>, name: String): String?
}
