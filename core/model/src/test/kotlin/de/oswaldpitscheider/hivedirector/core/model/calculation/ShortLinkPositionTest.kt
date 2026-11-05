package de.oswaldpitscheider.hivedirector.core.model.calculation

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// AL-05: a shared Google Maps short link is looked up with a few redirects.
class ShortLinkPositionTest {

    private val pin = "https://www.google.com/maps/place/Name/data=!4m6!3m5!1s0x1:0x2!7e2!8m2!3d46.5!4d11.25!18m1!1e1?utm_source=mstt_1"

    /** Answers from [redirects] and remembers what was asked. */
    private class Redirects(val redirects: Map<String, String?>) : RedirectSource {
        val asked = mutableListOf<String>()

        override suspend fun redirectOf(url: String): String? {
            asked += url
            return redirects[url]
        }
    }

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
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbCdEf123" to pin))

        val point = ShortLinkPosition(redirects).of("Hof 1\nhttps://maps.app.goo.gl/AbCdEf123")

        assertEquals(GeoPoint(46.5, 11.25), point)
        assertEquals(listOf("https://maps.app.goo.gl/AbCdEf123"), redirects.asked)
    }

    @Test
    fun `AL-05 a second redirect is followed, a relative address is read against the one before`() = runTest {
        val redirects = Redirects(
            mapOf(
                "https://goo.gl/maps/AbC" to "https://maps.app.goo.gl/Second",
                "https://maps.app.goo.gl/Second" to "/maps/search/?api=1&query=46.5,11.25",
            ),
        )

        assertEquals(GeoPoint(46.5, 11.25), ShortLinkPosition(redirects).of("https://goo.gl/maps/AbC"))
        assertEquals(listOf("https://goo.gl/maps/AbC", "https://maps.app.goo.gl/Second"), redirects.asked)
    }

    @Test
    fun `AL-05 a consent page of Google carries the address it continues to`() = runTest {
        val consent = "https://consent.google.com/m?continue=" + java.net.URLEncoder.encode(pin, Charsets.UTF_8) + "&gl=IT&hl=de"
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to consent))

        assertEquals(GeoPoint(46.5, 11.25), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
    }

    @Test
    fun `AL-05 a consent page that continues to another short link is followed to it`() = runTest {
        val consent = "https://consent.google.com/m?continue=" + java.net.URLEncoder.encode("https://goo.gl/maps/Next", Charsets.UTF_8)
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to consent, "https://goo.gl/maps/Next" to pin))

        assertEquals(GeoPoint(46.5, 11.25), ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
    }

    @Test
    fun `AL-05 a redirect to any other address is not followed, and nothing is asked of it`() = runTest {
        val redirects = Redirects(mapOf("https://maps.app.goo.gl/AbC" to "https://example.com/somewhere"))

        assertNull(ShortLinkPosition(redirects).of("https://maps.app.goo.gl/AbC"))
        assertEquals(listOf("https://maps.app.goo.gl/AbC"), redirects.asked)
    }

    @Test
    fun `AL-05 no answer, no redirect or an answer without a position give nothing`() = runTest {
        assertNull(ShortLinkPosition(Redirects(emptyMap())).of("https://maps.app.goo.gl/AbC"))
        assertNull(ShortLinkPosition(Redirects(mapOf("https://maps.app.goo.gl/AbC" to "https://www.google.com/maps/place/Name"))).of("https://maps.app.goo.gl/AbC"))
    }

    @Test
    fun `AL-05 at most five redirects are followed`() = runTest {
        val chain = (1..9).associate { "https://goo.gl/maps/L$it" to "https://goo.gl/maps/L${it + 1}" } + ("https://goo.gl/maps/L10" to pin)
        val redirects = Redirects(chain)

        assertNull(ShortLinkPosition(redirects).of("https://goo.gl/maps/L1"))
        assertEquals(5, redirects.asked.size)
    }

    @Test
    fun `AL-05 a text without a short link asks nothing`() = runTest {
        val redirects = Redirects(emptyMap())

        assertNull(ShortLinkPosition(redirects).of("hello https://example.com"))
        assertTrue(redirects.asked.isEmpty())
    }
}
