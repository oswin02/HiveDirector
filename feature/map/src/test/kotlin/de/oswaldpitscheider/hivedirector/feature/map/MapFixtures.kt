package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeMapEngine
import de.oswaldpitscheider.hivedirector.core.testing.FakeMapStyle
import de.oswaldpitscheider.hivedirector.core.testing.FakeMapTileStatus
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository

class LastPosition(var found: PositionResult.Found? = null) : PositionProvider {
    override suspend fun current(): PositionResult = error("The map never takes a new position (AM-01)")

    override fun lastKnown() = found
}

class MapFakes {
    val engine = FakeMapEngine()
    val tiles = FakeMapTileStatus()
    val style = FakeMapStyle()
    val errors = FakeErrorLog()
    val settings = FakeSettingsRepository().apply { mapNoteServer.value = style.serverId }

    fun session() = MapSession(engine, tiles, style, settings, errors)
}
