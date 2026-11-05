package de.oswaldpitscheider.hivedirector.core.data.network

import com.sun.net.httpserver.HttpServer
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList

// AL-05: one request, the redirect read, nothing followed.
class HttpRedirectSourceTest {

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val agents = CopyOnWriteArrayList<String?>()
    private val hits = CopyOnWriteArrayList<String>()
    private val log = FakeErrorLog()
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

    private fun source(timeoutMillis: Int = HttpRedirectSource.TIMEOUT_MILLIS) = HttpRedirectSource(log, timeoutMillis)

    @Test
    fun `AL-05 the address a redirect leads to is returned, and the redirect is not followed`() = runBlocking {
        assertEquals("/long?x=1", source().redirectOf("$base/short"))
        assertEquals(listOf("/short"), hits.toList())
    }

    @Test
    fun `AL-05 only a plain user agent naming the app is sent`() = runBlocking {
        source().redirectOf("$base/short")

        assertEquals(listOf(HttpRedirectSource.USER_AGENT), agents.toList())
    }

    @Test
    fun `AL-05 an address that does not redirect gives nothing`() = runBlocking {
        assertNull(source().redirectOf("$base/long"))
        assertTrue(log.problems.isEmpty())
    }

    @Test
    fun `AL-05 no connection gives nothing and is written to the error log without the address`() = runBlocking {
        val unreachable = "$base/short"
        server.stop(0)

        assertNull(source().redirectOf(unreachable))

        assertEquals(1, log.problems.size)
        assertEquals(ErrorArea.SHORT_LINK, log.problems.single().first)
        assertTrue(log.problems.single().second, !log.problems.single().second.contains("127.0.0.1"))
    }

    @Test
    fun `AL-05 an answer that takes too long gives nothing after the time limit`() = runBlocking {
        assertNull(source(timeoutMillis = 300).redirectOf("$base/slow"))

        assertEquals(1, log.problems.size)
    }
}
