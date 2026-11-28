package de.oswaldpitscheider.hivedirector.core.data.map

import android.content.Context
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.map.MapEngine
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import org.maplibre.android.MapLibre
import org.maplibre.android.log.Logger
import org.maplibre.android.module.http.HttpRequestUtil
import org.maplibre.android.offline.OfflineManager

/**
 * MapLibre, started without a key before the first map (AM-08): silent, with the app's own HTTP client and a cache of at
 * most 100 MB that follows the server's cache headers (AM-09). Needs the native library, so it runs on a device only.
 */
class MapLibreEngine(private val context: Context, private val interceptor: TileRequestInterceptor, private val errorLog: ErrorLog) : MapEngine {
    private var started = false

    @Synchronized
    override fun ensure() {
        if (started) return
        // Nothing goes to Android's system log.
        Logger.setVerbosity(Logger.NONE)
        MapLibre.getInstance(context)
        HttpRequestUtil.setLogEnabled(false)
        HttpRequestUtil.setPrintRequestUrlOnFailure(false)
        HttpRequestUtil.setOkHttpClient(OkHttpClient.Builder().addInterceptor(interceptor).build())
        OfflineManager.getInstance(context).setMaximumAmbientCacheSize(
            OsmTiles.MAX_CACHE_BYTES,
            callback { problem -> if (problem != null) errorLog.problem(ErrorArea.MAP, "cache size not set: $problem") },
        )
        started = true
    }

    /** Empties and compacts the cache; null, or what went wrong. MapLibre wants this on the main thread. */
    suspend fun emptyCache(): String? {
        ensure()
        val manager = OfflineManager.getInstance(context)
        return await { manager.clearAmbientCache(it) } ?: await { manager.packDatabase(it) }
    }

    private suspend fun await(call: (OfflineManager.FileSourceCallback) -> Unit): String? =
        suspendCancellableCoroutine { continuation -> call(callback { continuation.resume(it) }) }

    private fun callback(done: (String?) -> Unit) = object : OfflineManager.FileSourceCallback {
        override fun onSuccess() = done(null)

        override fun onError(message: String) = done(message)
    }
}
