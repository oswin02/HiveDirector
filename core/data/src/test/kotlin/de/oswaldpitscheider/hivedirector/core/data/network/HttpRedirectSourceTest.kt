package de.oswaldpitscheider.hivedirector.core.data.network

import com.sun.net.httpserver.HttpServer
import de.oswaldpitscheider.hivedirector.core.model.calculation.Redirect
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList

// AL-05: one request, the redirect read, nothing followed.
class HttpRedirectSourceTest {

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val agents = CopyOnWriteArrayList<String?>()
    private val hits = CopyOnWriteArrayList<String>()
    private val base get() = "http://127.0.0.1:${server.address.port}"

    init {
        server.createContext("/short") { exchange ->
            hits += exchange.requestURI.path
            agents += exchange.requestHeaders.getFirst("User-Agent")
            exchange.responseHeaders.add("Location", "/long?x=1")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        server.createContext("/long") { exchange ->
            hits += exchange.requestURI.path
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        server.createContext("/slow") { exchange ->
            Thread.sleep(1_500)
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }
        server.start()
    }

    @After
    fun stop() = server.stop(0)

    private fun source(timeoutMillis: Int = HttpRedirectSource.TIMEOUT_MILLIS) = HttpRedirectSource(timeoutMillis)

    @Test
    fun `AL-05 the address a redirect leads to is returned, and the redirect is not followed`() = runBlocking {
        assertEquals(Redirect.To("/long?x=1"), source().redirectOf("$base/short"))
        assertEquals(listOf("/short"), hits.toList())
    }

    @Test
    fun `AL-05 only a plain user agent naming the app is sent`() = runBlocking {
        source().redirectOf("$base/short")

        assertEquals(listOf(HttpRedirectSource.USER_AGENT), agents.toList())
    }

    @Test
    fun `AL-05 an address that does not redirect answers with its status`() = runBlocking {
        assertEquals(Redirect.None(200), source().redirectOf("$base/long"))
        assertEquals(Redirect.None(404), source().redirectOf("$base/unknown"))
    }

    @Test
    fun `AL-05 a redirect without a place to go to answers with its status`() = runBlocking {
        server.createContext("/empty") { exchange ->
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }

        assertEquals(Redirect.None(302), source().redirectOf("$base/empty"))
    }

    @Test
    fun `AL-05 no connection is returned with the class of the exception, not with the address`() = runBlocking {
        val unreachable = "$base/short"
        server.stop(0)

        val answer = source().redirectOf(unreachable)

        assertTrue("$answer", answer is Redirect.Unreachable)
        assertTrue("$answer", !answer.toString().contains("127.0.0.1"))
        assertTrue("$answer", (answer as Redirect.Unreachable).cause.endsWith("Exception"))
    }

    @Test
    fun `AL-05 an answer that takes too long is returned as no connection after the time limit`() = runBlocking {
        val answer = source(timeoutMillis = 300).redirectOf("$base/slow")

        assertEquals(Redirect.Unreachable("SocketTimeoutException"), answer)
    }
}
