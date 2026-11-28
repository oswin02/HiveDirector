package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.map.MapEngine
import de.oswaldpitscheider.hivedirector.core.model.map.MapStyle
import de.oswaldpitscheider.hivedirector.core.model.map.MapTileStatus
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * What every open map shows beside its content. [showSurface] is false until the note was read, so that no tile loads
 * before (AM-11), and when the map library does not start.
 */
data class MapFrame(
    val showSurface: Boolean = false,
    val showNote: Boolean = false,
    val tiles: TileState = TileState.UNKNOWN,
)

/** The opening of a map, shared by both maps (AM-10, AM-11). */
class MapSession @Inject constructor(
    private val engine: MapEngine,
    private val tiles: MapTileStatus,
    private val style: MapStyle,
    private val settings: SettingsRepository,
    private val errorLog: ErrorLog,
) {
    val styleJson: String get() = style.styleJson

    /** Called once per opened map. */
    fun open(): Flow<MapFrame> {
        errorLog.step(Steps.MAP_OPENED)
        val started = runCatching { engine.ensure() }
            .onFailure { errorLog.error(ErrorArea.MAP, it) }
            .isSuccess
        tiles.mapOpened()
        return combine(settings.mapNoteServer, tiles.state) { noteServer, state ->
            val note = noteServer != style.serverId
            MapFrame(
                showSurface = started && !note,
                showNote = note,
                tiles = if (started) state else TileState.UNAVAILABLE,
            )
        }
    }

    suspend fun noteRead() = settings.setMapNoteServer(style.serverId)
}
