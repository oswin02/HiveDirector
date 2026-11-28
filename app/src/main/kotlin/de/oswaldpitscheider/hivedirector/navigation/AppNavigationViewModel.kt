package de.oswaldpitscheider.hivedirector.navigation

import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import de.oswaldpitscheider.hivedirector.core.model.CalendarFocus
import de.oswaldpitscheider.hivedirector.core.model.DueSwitch
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.calculation.PositionText
import de.oswaldpitscheider.hivedirector.core.model.calculation.ShortLinks
import de.oswaldpitscheider.hivedirector.core.model.calculation.ShortLinkLookup
import de.oswaldpitscheider.hivedirector.core.model.calculation.ShortLinkPosition
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.feature.hives.SharedPositionRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.notification.NotificationTarget
import de.oswaldpitscheider.hivedirector.feature.scanner.ScanLinkRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps the back stack across configuration changes such as rotation; every screen shown goes to the trail (ER-08). */
@HiltViewModel
class AppNavigationViewModel @Inject constructor(
    private val log: ErrorLog,
    private val settings: SettingsRepository,
    private val apiaries: ApiaryRepository,
    private val shortLinks: ShortLinkPosition,
    private val calendarFocus: CalendarFocus,
    view: ViewMode,
) : ViewModel() {
    /** BU-02: whether the bar shows the area Business; null until the stored view is read, so the bar shows no area it may not have. */
    val extended: StateFlow<Boolean?> = view.extended.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val backStack = AppBackStack { log.step(Steps.screen(screenName(it))) }

    init {
        // LO-16: opens on the area used last, else by the number of apiaries.
        viewModelScope.launch {
            val last = settings.lastArea.first()
            val count = if (last != null) 0 else apiaries.observeAll().first().size
            backStack.start(StartArea.of(last, count))
        }
        // BU-02: the simplified view has no area Business; who is there (or comes back to it) goes to the start area.
        viewModelScope.launch {
            combine(extended, backStack.state) { on, state -> on == false && state.area == NavArea.BUSINESS }
                .filter { it }
                .collect { backStack.select(TopLevelDestination.START) }
        }
        // CA-06: "Due" opens on the switch used last; the overview the first time.
        viewModelScope.launch {
            backStack.setLastDue(if (settings.dueSwitch.first() == DueSwitch.CALENDAR) TopLevelDestination.CALENDAR else TopLevelDestination.DUE)
        }
        viewModelScope.launch {
            backStack.state.map { it.selected }.distinctUntilChanged().filter { it.area == NavArea.DUE }
                .collect { settings.setDueSwitch(if (it == TopLevelDestination.CALENDAR) DueSwitch.CALENDAR else DueSwitch.OVERVIEW) }
        }
        // Every area shown after the first one is remembered; the first is the default, not a choice.
        viewModelScope.launch {
            backStack.state.map { it.selected }.distinctUntilChanged().drop(1).collect { settings.setLastArea(it.name) }
        }
    }

    /** LO-11, RM-36, CA-05: the daily notification opens the due overview, or the calendar on a day with only events. */
    fun open(target: NotificationTarget) = when (target) {
        NotificationTarget.Due -> backStack.select(TopLevelDestination.DUE)
        // CA-05: a day with only events opens the calendar, which shows today.
        NotificationTarget.Calendar -> {
            backStack.select(TopLevelDestination.CALENDAR)
            calendarFocus.showToday()
        }
    }

    /** AL-05: a shared place without a position shows a message once; closing it clears it. */
    private val _noPositionShared = MutableStateFlow(false)
    val noPositionShared: StateFlow<Boolean> = _noPositionShared.asStateFlow()

    /** AL-05: a shared Google Maps short link is being looked up; the app says so and the look-up can be cancelled. */
    private val _resolvingShared = MutableStateFlow(false)
    val resolvingShared: StateFlow<Boolean> = _resolvingShared.asStateFlow()

    private var lookup: Job? = null

    fun cancelLookup() {
        lookup?.cancel()
        lookup = null
        _resolvingShared.value = false
    }

    /** AL-05: a place shared from a map app leads to the choice of the apiary, or says that it holds no position. */
    fun openSharedText(text: String?) {
        cancelLookup()
        val point = text?.let(PositionText::shared)
        when {
            point != null -> openSharedPosition(point)
            // A Google Maps short link holds no coordinates; one request tells where it leads (ADR 0052).
            text != null && ShortLinks.find(text) != null -> {
                _resolvingShared.value = true
                lookup = viewModelScope.launch {
                    val found = shortLinks.of(text)
                    _resolvingShared.value = false
                    when (found) {
                        is ShortLinkLookup.Found -> openSharedPosition(found.point)
                        is ShortLinkLookup.Failed -> {
                            // The reason holds no address of a place (ER-02); it tells why the link led nowhere.
                            log.problem(ErrorArea.SHORT_LINK, "Shared short link gave no position: ${found.reason}")
                            _noPositionShared.value = true
                        }
                    }
                }
            }
            else -> _noPositionShared.value = true
        }
    }

    private fun openSharedPosition(point: GeoPoint) =
        backStack.open(TopLevelDestination.START, SharedPositionRoute(point.latitude, point.longitude))

    fun dismissNoPositionShared() {
        _noPositionShared.value = false
    }

    /** QR-26: a label's link opened outside the app is handled like a scan, above the start screen. */
    fun openLabelLink(link: String) = backStack.open(TopLevelDestination.START, ScanLinkRoute(link))
}
