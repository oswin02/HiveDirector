package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The selected tab and the screens of its history; the last entry is shown. */
data class NavigationState(val selected: TopLevelDestination, val entries: List<NavKey>) {
    /** The scanner is reachable in one tap from every tab's start screen. */
    val showsScanButton: Boolean get() = entries.size == 1
}

/**
 * Back stack of the whole app (ADR 0018). Each tab keeps its own history.
 * Back on another tab's start screen goes to the start tab; back on the start tab's
 * start screen is not handled, so the app closes.
 */
class AppBackStack {
    private val histories: MutableMap<TopLevelDestination, List<NavKey>> =
        TopLevelDestination.entries.associateWith { listOf(it.root) }.toMutableMap()

    private val _state = MutableStateFlow(stateOf(TopLevelDestination.START))
    val state: StateFlow<NavigationState> = _state.asStateFlow()

    fun select(tab: TopLevelDestination) {
        if (tab == _state.value.selected) histories[tab] = listOf(tab.root)
        _state.value = stateOf(tab)
    }

    fun navigate(key: NavKey) {
        val tab = _state.value.selected
        histories[tab] = histories.getValue(tab) + key
        _state.value = stateOf(tab)
    }

    /** Shows [key] above the start screen of [tab], e.g. from a notification (RM-36). */
    fun open(tab: TopLevelDestination, key: NavKey) {
        histories[tab] = listOf(tab.root, key)
        _state.value = stateOf(tab)
    }

    /** Returns false when there is nothing to go back to and the app should close. */
    fun back(): Boolean {
        val tab = _state.value.selected
        val history = histories.getValue(tab)
        if (history.size > 1) {
            histories[tab] = history.dropLast(1)
            _state.value = stateOf(tab)
            return true
        }
        if (tab != TopLevelDestination.START) {
            _state.value = stateOf(TopLevelDestination.START)
            return true
        }
        return false
    }

    private fun stateOf(tab: TopLevelDestination) = NavigationState(tab, histories.getValue(tab))
}
