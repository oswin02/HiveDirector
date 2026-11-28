package de.oswaldpitscheider.hivedirector.core.data.map

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

/** What became of the tile requests of the open map (AM-10). */
interface TileStatusRecorder {
    fun loaded()

    fun refused(status: Int)

    fun failed(error: IOException)
}

/** AM-08: names the app with its version and the website on every tile request, and records the outcome (AM-10). */
class TileRequestInterceptor(private val userAgent: String, private val recorder: TileStatusRecorder) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            // header() replaces what MapLibre set.
            .header("User-Agent", userAgent)
            .header("Referer", OsmTiles.REFERER)
            .build()
        val response = try {
            chain.proceed(request)
        } catch (e: IOException) {
            // A request the map itself cancelled, e.g. a tile scrolled away, is no failure.
            if (!chain.call().isCanceled()) recorder.failed(e)
            throw e
        }
        if (response.code >= 400) recorder.refused(response.code) else recorder.loaded()
        return response
    }
}
