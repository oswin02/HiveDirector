package de.oswaldpitscheider.hivedirector.core.data.map

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.map.MapCache
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AM-09: MapLibre's tile cache. [empty] empties and compacts it and returns null, or what went wrong; the space freed is
 * the difference of the size of [cacheFile] before and after.
 */
class MapLibreMapCache(
    private val cacheFile: () -> File,
    private val errorLog: ErrorLog,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val empty: suspend () -> String?,
) : MapCache {
    override suspend fun clear(): Long? {
        val before = size()
        val problem = empty()
        if (problem != null) {
            errorLog.problem(ErrorArea.MAP, "cache not emptied: $problem")
            return null
        }
        return (before - size()).coerceAtLeast(0)
    }

    private suspend fun size(): Long = withContext(io) { cacheFile().length() }

    companion object {
        /** MapLibre's database in the app's files folder; the extraction rules leave it out of the backup (AM-09). */
        const val FILE_NAME = "mbgl-offline.db"
    }
}
