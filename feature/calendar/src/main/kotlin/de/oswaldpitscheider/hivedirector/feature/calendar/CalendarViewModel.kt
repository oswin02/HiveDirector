package de.oswaldpitscheider.hivedirector.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.CalendarFocus
import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DueFilter
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarDays
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.CalendarMonth
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItem
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

data class CalendarState(
    val loading: Boolean = true,
    val today: LocalDate,
    /** CA-07: the view used last, the month the first time. */
    val view: CalendarView = CalendarView.MONTH,
    val month: YearMonth,
    val selectedDay: LocalDate,
    /** CA-08: the weeks of [month], Monday first, with the dots of their days. */
    val weeks: List<List<CalendarCell>> = emptyList(),
    /** CA-08: the entries of [selectedDay]. */
    val dayRows: List<CalendarRow> = emptyList(),
    /** CA-09: the days from today on that have entries. */
    val agenda: List<AgendaDay> = emptyList(),
    /** CA-12: the groups that are open. */
    val expanded: Set<String> = emptySet(),
    /** LO-10, CA-14: the apiaries to filter by, and the one chosen. */
    val apiaries: List<Pair<UUID, String>> = emptyList(),
    val apiaryId: UUID? = null,
    /** WA-04: limited to this device's person, offered once there are people. */
    val onlyMine: Boolean = false,
    val canLimitToMine: Boolean = false,
    /** RM-44: the device switch; while off, no inspections are shown. */
    val inspectionReminders: Boolean = true,
) {
    /** CA-02: the start date of a new event: the selected day in the month, today in the agenda. */
    val newEventDay: LocalDate get() = if (view == CalendarView.MONTH) selectedDay else today
}

/** The calendar: events and due items by month or as an agenda (CA-06 to CA-15). */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    source: DueItemsSource,
    events: CalendarEventRepository,
    apiaries: ApiaryRepository,
    persons: PersonRepository,
    private val settings: SettingsRepository,
    private val filter: DueFilter,
    private val focus: CalendarFocus,
    clock: Clock,
    zones: TimeZoneProvider,
    @ComputationDispatcher computation: CoroutineDispatcher,
) : ViewModel() {

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val month = MutableStateFlow(YearMonth.from(today))
    private val selectedDay = MutableStateFlow(today)
    private val expanded = MutableStateFlow<Set<String>>(emptySet())

    private class Data(
        val due: List<DueItem>,
        val apiaryOf: Map<UUID, UUID>,
        val colonyNames: Map<UUID, String>,
        val events: List<CalendarEvent>,
        val apiaries: List<Apiary>,
    )

    private val data = combine(
        source.items(today), source.apiaryOfColonies(), source.colonyNames(), events.observeAll(), apiaries.observeAll(), ::Data,
    )

    private class Choices(val view: CalendarView, val onlyMine: Boolean, val hasPeople: Boolean, val inspectionReminders: Boolean)

    private val choices = combine(settings.calendarView, settings.onlyMine, persons.observeAll(), settings.inspectionReminders) { view, mine, people, reminders ->
        Choices(view, mine, people.isNotEmpty(), reminders)
    }

    private class Position(val month: YearMonth, val day: LocalDate, val expanded: Set<String>, val apiaryId: UUID?)

    private val position = combine(month, selectedDay, expanded, filter.apiaryId, ::Position)

    val state: StateFlow<CalendarState> = combine(data, choices, position) { data, choices, position ->
        build(data, choices, position)
    }.flowOn(computation).stateIn(viewModelScope, SharingStarted.Eagerly, CalendarState(today = today, month = month.value, selectedDay = today))

    private fun build(data: Data, choices: Choices, position: Position): CalendarState {
        val names = CalendarNames(data.colonyNames, data.apiaries.associate { it.meta.id to it.name })
        val weeks = CalendarMonth.weeks(position.month)
        val range = if (choices.view == CalendarView.MONTH) weeks.first().first()..weeks.last().last() else CalendarDays.agendaRange(today)
        val entries = CalendarDays.entries(range, data.events, data.due, data.apiaryOf, today, position.apiaryId)
        fun rows(day: LocalDate, list: List<CalendarEntry>) = list.map { CalendarRows.of(it, day, names) }
        val month = choices.view == CalendarView.MONTH
        return CalendarState(
            loading = false,
            today = today,
            view = choices.view,
            month = position.month,
            selectedDay = position.day,
            weeks = if (month) weeks.map { week -> week.map { CalendarCell(it, CalendarDays.dots(entries[it].orEmpty())) } } else emptyList(),
            dayRows = if (month) rows(position.day, entries[position.day].orEmpty()) else emptyList(),
            agenda = if (month) emptyList() else entries.map { (day, list) -> AgendaDay(day, rows(day, list)) },
            expanded = position.expanded,
            apiaries = data.apiaries.map { it.meta.id to it.name },
            apiaryId = position.apiaryId,
            onlyMine = choices.onlyMine,
            canLimitToMine = choices.hasPeople,
            inspectionReminders = choices.inspectionReminders,
        )
    }

    init {
        // CA-05: the daily notification opens the calendar on today, also when it was left on another day.
        viewModelScope.launch { focus.today.collect { goToToday() } }
    }

    /** CA-07: kept on this device. */
    fun showView(view: CalendarView) {
        viewModelScope.launch { settings.setCalendarView(view) }
    }

    fun previousMonth() = showMonth(month.value.minusMonths(1))

    fun nextMonth() = showMonth(month.value.plusMonths(1))

    /** CA-07: the month of today, with today selected. */
    fun goToToday() = showMonth(YearMonth.from(today))

    /** CA-08: today in the month of today, else the first day of the month. */
    private fun showMonth(target: YearMonth) {
        month.value = target
        selectedDay.value = if (target == YearMonth.from(today)) today else target.atDay(1)
    }

    /** CA-08: a day of a neighbouring month shows that month. */
    fun selectDay(day: LocalDate) {
        month.value = YearMonth.from(day)
        selectedDay.value = day
    }

    /** CA-12: shows or hides the members of a group. */
    fun toggle(key: String) = expanded.update { if (key in it) it - key else it + key }

    /** CA-14: null shows all apiaries; the due overview follows. */
    fun setApiary(apiaryId: UUID?) = filter.setApiary(apiaryId)

    /** WA-04: kept on this device; the due overview and the notification follow. */
    fun setOnlyMine(on: Boolean) {
        viewModelScope.launch { settings.setOnlyMine(on) }
    }
}
