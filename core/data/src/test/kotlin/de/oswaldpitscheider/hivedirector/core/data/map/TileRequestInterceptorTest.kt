package de.oswaldpitscheider.hivedirector.core.data.map

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

// AM-08, AM-10: no test asks the real server.
class TileRequestInterceptorTest {
    private val results = mutableListOf<String>()
    private val recorder = object : TileStatusRecorder {
        override fun loaded() {
            results += "loaded"
        }

        override fun refused(status: Int) {
            results += "refused $status"
        }

        override fun failed(error: IOException) {
            results += "failed ${error.message}"
        }
    }
    private var sent: Request? = null

    private fun call(code: Int = 200, failure: IOException? = null) {
        val server = Interceptor { chain ->
            sent = chain.request()
            if (failure != null) throw failure
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code).message("x").body("".toResponseBody()).build()
        }
        val client = OkHttpClient.Builder().addInterceptor(TileRequestInterceptor(OsmTiles.userAgent("1.2.3"), recorder)).addInterceptor(server).build()
        client.newCall(Request.Builder().url("https://tiles.test/1/2/3.png").addHeader("User-Agent", "MapLibre Native/1").build()).execute().close()
    }

    @Test
    fun `AM-08 every request names the app with its version and the website, and nothing else is added`() {
        call()

        val request = checkNotNull(sent)
        assertEquals(listOf("HiveDirector/1.2.3 (+https://hivedirector.app)"), request.headers.values("User-Agent"))
        assertEquals(listOf("https://hivedirector.app"), request.headers.values("Referer"))
        assertEquals(setOf("User-Agent", "Referer"), request.headers.names())
    }

    @Test
    fun `AM-10 a tile that arrives or is unchanged counts as loaded`() {
        call(200)
        call(304)

        assertEquals(listOf("loaded", "loaded"), results)
    }

    @Test
    fun `AM-10 a refusal of the server is recorded with its status`() {
        call(429)

        assertEquals(listOf("refused 429"), results)
    }

    @Test
    fun `AM-10 a failed connection is recorded and passed on`() {
        assertThrows(IOException::class.java) { call(failure = IOException("offline")) }

        assertEquals(listOf("failed offline"), results)
    }
}
