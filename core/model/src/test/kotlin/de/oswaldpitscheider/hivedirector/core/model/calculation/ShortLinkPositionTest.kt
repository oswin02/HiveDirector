package de.oswaldpitscheider.hivedirector.core.model.calculation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// AL-05: a shared Google Maps short link is looked up with a few redirects.
class ShortLinkPositionTest {

    private val pin = "https://www.google.com/maps/place/Name/data=!4m6!3m5!1s0x1:0x2!7e2!8m2!3d46.5!4d11.25!18m1!1e1?utm_source=mstt_1"

    /** Answers from [redirects] (a missing address answers HTTP 404) and remembers what was asked. */
    private class Redirects(val redirects: Map<String, Redirect>) : RedirectSource {
        val asked = mutableListOf<String>()

        override suspend fun redirectOf(url: String): Redirect {
            asked += url
            return redirects[url] ?: Redirect.None(404)
        }
    }

    private fun redirectTo(location: String) = Redirect.To(location)

    private fun found(point: GeoPoint) = ShortLinkLookup.Found(point)

    @Test
    fun `AL-05 the short link in a shared text with an address is found`() {
        assertEquals(
            "https://maps.app.goo.gl/AbCdEf123?g_st=ac",
            ShortLinks.find("Hof 1, 39050 Ort\nhttps://maps.app.goo.gl/AbCdEf123?g_st=ac"),
        )
        assertEquals("https://goo.gl/maps/xYz789", ShortLinks.find("See https://goo.gl/maps/xYz789."))
        assertEquals("https://maps.app.goo.gl/AbC", ShortLinks.find("(https://maps.app.goo.gl/AbC)"))
    }

    @Test
    fun `AL-05 other links and text give no short link`() {
        listOf(
            "", "hello", "https://example.com/maps/x", "http://maps.app.goo.gl/AbC", "https://evil.example/maps.app.goo.gl/AbC",
            "https://maps.app.goo.gl.evil.example/AbC", "https://www.google.com/maps/@46.5,11.25,17z",
        ).forEach { assertNull(ShortLinks.find(it), it) }
    }

    @Test
    fun `AL-05 a redirect may lead only to the shortener and to Google's map and consent pages over https`() {
        listOf(
            "https://maps.app.goo.gl/AbC", "https://goo.gl/maps/AbC", "https://www.google.com/maps/place/X", "https://google.com/maps",
            "https://maps.google.com/?q=x", "https://consent.google.com/m?continue=x", "https://www.google.it/maps/place/X",
            "https://www.google.co.uk/maps", "https://www.google.com.br/maps",
        ).forEach { assertTrue(ShortLinks.mayFollow(it), it) }
        listOf(
            "http://www.google.com/maps", "https://example.com/", "https://www.google.com.evil.example/maps", "https://evilgoogle.com/maps",
            "ftp://maps.app.goo.gl/AbC", "not a url", "",
        ).forEach { assertFalse(ShortLinks.mayFollow(it), it) }
    }

    @Test
    fun `AL-05 a short link that redirects to an address with the pin gives its position`() = runTest {
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbCdEf123" to redirectTo(pin)))

        val result = ShortLinkPosition(redirects).of("Hof 1\nhttps://maps.app.goo.gl/AbCdEf123")

        assertEquals(found(GeoPoint(46.5, 11.25)), result)
        assertEquals(listOf("https://maps.app.goo.gl/AbCdEf123"), redirects.asked)
    }

    @Test
    fun `AL-05 a second redirect is followed, a relative address is read against the one before`() = runTest {
        val redirects = Redirects(
            mapOf(
                "https://goo.gl/maps/AbC" to redirectTo("https://maps.app.goo.gl/Second"),
                "https://maps.app.goo.gl/Second" to redirectTo("/maps/search/?api=1&query=46.5,11.25"),
            ),
        )

        assertEquals(found(GeoPoint(46.5, 11.25)), ShortLinkPosition(redirects).of("https://goo.gl/maps/AbC"))
        assertEquals(listOf("https://goo.gl/maps/AbC", "https://maps.app.goo.gl/Second"), redirects.asked)
    }

    @Test
    fun `AL-05 a consent page of Google carries the address it continues to`() = runTest {
        val consent = "https://consent.google.com/m?continue=" + java.net.URLEncoder.encode(pin, Charsets.UTF_8) + "&gl=IT&hl=de"
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to redirectTo(consent)))

        assertEquals(found(GeoPoint(46.5, 11.25)), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
    }

    @Test
    fun `AL-05 a consent page that continues to another short link is followed to it`() = runTest {
        val consent = "https://consent.google.com/m?continue=" + java.net.URLEncoder.encode("https://goo.gl/maps/Next", Charsets.UTF_8)
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to redirectTo(consent), "https://goo.gl/maps/Next" to redirectTo(pin)))

        assertEquals(found(GeoPoint(46.5, 11.25)), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
    }

    @Test
    fun `AL-05 a redirect to any other address is not followed, nothing is asked of it, and the reason names only its host`() = runTest {
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to redirectTo("https://example.com/somewhere?secret=1")))

        assertEquals(ShortLinkLookup.Failed("redirect to example.com not followed at step 1"), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
        assertEquals(listOf("https://maps.app.goo.gl/AbC"), redirects.asked)
    }

    @Test
    fun `AL-05 a text without a short link gives a reason and asks nothing`() = runTest {
        val redirects = Redirects(emptyMap())

        assertEquals(ShortLinkLookup.Failed("no short link in the text"), ShortLinkPosition(redirects).of("hello https://example.com"))
        assertTrue(redirects.asked.isEmpty())
    }

    @Test
    fun `AL-05 at most five redirects are followed`() = runTest {
        val chain = (1..9).associate { "https://goo.gl/maps/L$it" to redirectTo("https://goo.gl/maps/L${it + 1}") } + ("https://goo.gl/maps/L10" to redirectTo(pin))
        val redirects = Redirects(chain)

        assertEquals(ShortLinkLookup.Failed("no position after 5 redirects"), ShortLinkPosition(redirects).of("https://goo.gl/maps/L1"))
        assertEquals(5, redirects.asked.size)
    }

    @Test
    fun `AL-05 an answer without a position after a redirect to a Google page gives the reason`() = runTest {
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to redirectTo("https://www.google.com/maps/place/Name"), "https://www.google.com/maps/place/Name" to Redirect.None(200)))

        assertEquals(ShortLinkLookup.Failed("answered HTTP 200 at step 2"), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
    }

    @Test
    fun `AL-05 no connection gives a reason and is not asked again`() = runTest {
        val redirects = object : RedirectSource {
            var calls = 0

            override suspend fun redirectOf(url: String): Redirect {
                calls++
                return Redirect.Unreachable("UnknownHostException")
            }
        }

        assertEquals(ShortLinkLookup.Failed("no connection at step 1 (UnknownHostException)"), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
        assertEquals(1, redirects.calls)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `AL-05 a first step that answers without a redirect is asked once more after a short while`() = runTest {
        val answers = ArrayDeque(listOf<Redirect>(Redirect.None(404), redirectTo(pin)))
        val redirects = RedirectSource { answers.removeFirst() }

        val result = ShortLinkPosition(redirects, retryDelayMillis = 2_000).of("https://maps.app.goo.gl/AbC")

        assertEquals(found(GeoPoint(46.5, 11.25)), result)
        assertEquals(2_000, testScheduler.currentTime)
    }

    @Test
    fun `AL-05 the first step is asked at most twice, then the reason says so`() = runTest {
        var calls = 0
        val redirects = RedirectSource {
            calls++
            Redirect.None(404)
        }

        assertEquals(ShortLinkLookup.Failed("answered HTTP 404 at step 1, twice"), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
        assertEquals(2, calls)
    }

    @Test
    fun `AL-05 only the first step is asked again, a later step without a redirect ends the look-up at once`() = runTest {
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to redirectTo("https://www.google.com/maps/place/Name")))

        ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC")

        assertEquals(listOf("https://maps.app.goo.gl/AbC", "https://www.google.com/maps/place/Name"), redirects.asked)
    }
}
