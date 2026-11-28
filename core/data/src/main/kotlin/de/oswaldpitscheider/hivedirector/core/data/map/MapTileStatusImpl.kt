package de.oswaldpitscheider.hivedirector.core.data.map

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.map.MapTileStatus
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AM-10: whether the tiles of the open map arrive. One failure per opened map reaches the error log, with the status or the
 * kind of error only: an address or a message could tell the area shown.
 */
class MapTileStatusImpl(private val errorLog: ErrorLog, private val isOnline: () -> Boolean) : MapTileStatus, TileStatusRecorder {
    private val _state = MutableStateFlow(TileState.UNKNOWN)
    override val state: StateFlow<TileState> = _state.asStateFlow()
    private val logged = AtomicBoolean()

    override fun mapOpened() {
        logged.set(false)
        _state.value = TileState.UNKNOWN
        if (!isOnline()) unavailable("no connection")
    }

    override fun loaded() {
        _state.value = TileState.LOADED
    }

    override fun refused(status: Int) = unavailable("HTTP $status")

    override fun failed(error: IOException) = unavailable(error.javaClass.simpleName)

    private fun unavailable(reason: String) {
        _state.value = TileState.UNAVAILABLE
        if (logged.compareAndSet(false, true)) errorLog.problem(ErrorArea.MAP, "tiles unavailable: $reason")
    }
}
