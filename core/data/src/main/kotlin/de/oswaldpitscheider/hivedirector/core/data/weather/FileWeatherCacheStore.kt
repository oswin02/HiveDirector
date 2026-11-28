package de.oswaldpitscheider.hivedirector.core.data.weather

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheCodec
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * The cache as one JSON file in the app's no-backup folder, like the error log: neither synced nor in Android's backup
 * (GD-16, ADR 0101). An unreadable file is replaced with an empty cache. Failing to write is reported, never thrown:
 * the weather data are rebuilt from the internet and nothing else depends on them (GD-21).
 */
class FileWeatherCacheStore(private val file: File, private val errorLog: ErrorLog) : WeatherCacheStore {
    override suspend fun load(): WeatherCache = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext WeatherCache.EMPTY
        val text = try {
            file.readText()
        } catch (e: IOException) {
            errorLog.error(ErrorArea.WEATHER, e)
            null
        }
        text?.let(WeatherCacheCodec::decode) ?: replaceByEmpty(text != null)
    }

    override suspend fun save(cache: WeatherCache) = withContext(Dispatchers.IO) {
        write(WeatherCacheCodec.encode(cache))
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        if (file.exists() && !file.delete()) errorLog.problem(ErrorArea.WEATHER, "The weather cache file could not be deleted")
    }

    private fun replaceByEmpty(wasText: Boolean): WeatherCache {
        if (wasText) errorLog.problem(ErrorArea.WEATHER, "The weather cache file was unreadable and is replaced by an empty one")
        write(WeatherCacheCodec.encode(WeatherCache.EMPTY))
        return WeatherCache.EMPTY
    }

    /** Writes next to the file and renames, so a stop in the middle leaves the old file. */
    private fun write(text: String) {
        try {
            file.parentFile?.mkdirs()
            val temp = File(file.path + ".tmp")
            temp.writeText(text)
            if (!temp.renameTo(file)) file.writeText(text)
        } catch (e: IOException) {
            errorLog.error(ErrorArea.WEATHER, e)
        }
    }
}
