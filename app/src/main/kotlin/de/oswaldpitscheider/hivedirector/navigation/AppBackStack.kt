package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.hives.ApiaryColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveDetailRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScannerRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** The selected tab and the screens of its history; the last entry is shown. */
data class NavigationState(
    val selected: TopLevelDestination,
    val entries: List<NavKey>,
    /** LO-18: the apiary shown on the apiary page in front after swiping; null while it shows the one it was opened with. */
    val shownApiaryId: UUID? = null,
) {
    val area: NavArea get() = selected.area

    /** The scanner is reachable in one tap from every tab's start screen, the colony list of an apiary, and the colony and hive detail (LS-02). */
    val showsScanButton: Boolean
        get() = entries.size == 1 || entries.last().let { it is ApiaryColoniesRoute || it is ColonyDetailRoute || it is HiveDetailRoute }

    /** QR-57: the scanner the scan button opens; on the colony list of an apiary it knows the apiary shown (LO-18), on the colony and hive detail it knows none. */
    val scanRoute: ScannerRoute
        get() = ScannerRoute((entries.last() as? ApiaryColoniesRoute)?.let { shownApiaryId ?: it.apiaryId })
}

/**
 * Back stack of the whole app (ADR 0018). Each view keeps its own history; "Bees" and "Due" have two (LO-15, CA-06).
 * Back on the start screen of another area goes to "Bees", on the view used last; back on the start screen of "Bees"
 * is not handled, so the app closes. [onShow] hears of every screen that comes to the front (ER-08).
 */
class AppBackStack(private val onShow: (NavKey) -> Unit = {}) {
    private val histories: MutableMap<TopLevelDestination, List<NavKey>> =
        TopLevelDestination.entries.associateWith { listOf(it.root) }.toMutableMap()

    /** The view of "Bees" shown last (LO-16). */
    private var lastBees = TopLevelDestination.START

    /** CA-06: the switch of "Due" shown last. */
    private var lastDue = TopLevelDestination.DUE

    private val _state = MutableStateFlow(stateOf(TopLevelDestination.START))
    val state: StateFlow<NavigationState> = _state.asStateFlow()

    /** True once something was selected or opened, so that a late start area changes nothing (LO-16). */
    private var touched = false

    /** LO-16: opens on [tab], unless something was opened already. */
    fun start(tab: TopLevelDestination) {
        if (!touched) show(tab)
    }

    fun select(tab: TopLevelDestination) {
        touched = true
        if (tab == _state.value.selected) histories[tab] = listOf(tab.root)
        show(tab)
    }

    /** A tap on [area] in the bar: "Bees" opens on the view used last; the area that is shown returns to its start screen. */
    fun selectArea(area: NavArea) {
        val target = when (area) {
            NavArea.BEES -> lastBees
            NavArea.DUE -> lastDue
            else -> area.views.first()
        }
        select(if (_state.value.area == area) _state.value.selected else target)
    }

    /** CA-06: the switch of "Due" used last, read from the device at the start; a tap on "Due" opens it. */
    fun setLastDue(tab: TopLevelDestination) {
        if (tab.area == NavArea.DUE) lastDue = tab
    }

    fun navigate(key: NavKey) {
        touched = true
        val tab = _state.value.selected
        histories[tab] = histories.getValue(tab) + key
        show(tab)
    }

    /** Shows [key] above the start screen of [tab], e.g. from a notification (RM-36). */
    fun open(tab: TopLevelDestination, key: NavKey) {
        touched = true
        histories[tab] = listOf(tab.root, key)
        show(tab)
    }

    /** Returns false when there is nothing to go back to and the app should close. */
    fun back(): Boolean {
        val tab = _state.value.selected
        val history = histories.getValue(tab)
        if (history.size > 1) {
            histories[tab] = history.dropLast(1)
            show(tab)
            return true
        }
        if (tab.area != NavArea.BEES) {
            show(lastBees)
            return true
        }
        return false
    }

    private fun stateOf(tab: TopLevelDestination, shownApiaryId: UUID? = null) =
        NavigationState(tab, histories.getValue(tab), shownApiaryId)

    /** LO-18: the apiary page in front now shows [apiaryId], after a swipe. Forgotten when another screen comes to the front. */
    fun showApiary(apiaryId: UUID) {
        if (_state.value.entries.last() is ApiaryColoniesRoute) _state.value = _state.value.copy(shownApiaryId = apiaryId)
    }

    /** Shows [tab] and reports the screen in front when it changed (ER-08). */
    private fun show(tab: TopLevelDestination) {
        val before = _state.value.entries.last()
        if (tab.area == NavArea.BEES) lastBees = tab
        if (tab.area == NavArea.DUE) lastDue = tab
        val front = histories.getValue(tab).last()
        _state.value = stateOf(tab, _state.value.shownApiaryId.takeIf { front == before && tab == _state.value.selected })
        if (front != before) onShow(front)
    }
}

/** ER-08: the screen's type without "Route", never its arguments, which may name a record. */
fun screenName(key: NavKey): String = key::class.simpleName?.removeSuffix("Route") ?: "Unknown"

