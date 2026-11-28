package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * CA-05: a one-shot request to show today in the calendar. The daily notification sends it, the calendar consumes it, so the
 * calendar opens on the month of today with today selected even if it was left on another day. Nothing is kept: a calendar
 * that is not alive starts on today anyway.
 */
class CalendarFocus {
    private val _today = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val today: Flow<Unit> = _today.asSharedFlow()

    fun showToday() {
        _today.tryEmit(Unit)
    }
}
