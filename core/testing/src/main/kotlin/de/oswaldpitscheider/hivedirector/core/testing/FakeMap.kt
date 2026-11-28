package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.map.MapCache
import de.oswaldpitscheider.hivedirector.core.model.map.MapEngine
import de.oswaldpitscheider.hivedirector.core.model.map.MapStyle
import de.oswaldpitscheider.hivedirector.core.model.map.MapTileStatus
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import kotlinx.coroutines.flow.MutableStateFlow

class FakeMapTileStatus : MapTileStatus {
    override val state = MutableStateFlow(TileState.UNKNOWN)
    var opened = 0

    override fun mapOpened() {
        opened++
    }
}

class FakeMapEngine : MapEngine {
    var started = false

    override fun ensure() {
        started = true
    }
}

class FakeMapStyle(override val styleJson: String = "{}", override val serverId: String = "tiles.test") : MapStyle

class FakeMapCache(var freed: Long? = 0L) : MapCache {
    var cleared = 0

    override suspend fun clear(): Long? {
        cleared++
        return freed
    }
}
