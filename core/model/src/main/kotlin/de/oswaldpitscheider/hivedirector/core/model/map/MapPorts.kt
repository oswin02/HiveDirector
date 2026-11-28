package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Starts the map library before the first map view; may be called more than once. */
interface MapEngine {
    fun ensure()
}

/** The style of the map: its tile source (AM-07). [serverId] names the tile server (AM-11). */
interface MapStyle {
    val styleJson: String
    val serverId: String
}

enum class TileState { UNKNOWN, LOADED, UNAVAILABLE }

/** AM-10: whether the tiles of the open map arrive. */
interface MapTileStatus {
    val state: StateFlow<TileState>

    /** Called when a map opens: the status starts afresh, and UNAVAILABLE at once without a connection. */
    fun mapOpened()
}

/** AM-09: the tile cache of this device. */
interface MapCache {
    /** Empties the cache and returns the bytes freed, or null when it failed. */
    suspend fun clear(): Long?
}

/** AM-02: the position chosen on the map, handed to the apiary edit that opened it. Never stored or synced. */
class PickedPosition {
    private val _position = MutableStateFlow<GeoPoint?>(null)
    val position: StateFlow<GeoPoint?> = _position.asStateFlow()

    fun pick(point: GeoPoint) {
        _position.value = point
    }

    /** Called once the edit took the position, and before a map opens, so an old pick is not taken. */
    fun clear() {
        _position.value = null
    }
}
