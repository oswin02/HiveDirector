package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder

/** Where Google Maps' shortener may be asked, and which redirects may be followed (AL-05, ADR 0052). */
object ShortLinks {
    private val shortLink = Regex("""https://(?:maps\.app\.goo\.gl|goo\.gl/maps)/\S+""", RegexOption.IGNORE_CASE)
    private val googleHost = Regex("""(?:maps\.app\.goo\.gl|goo\.gl|(?:www\.|maps\.|consent\.)?google\.(?:com|co\.[a-z]{2}|com\.[a-z]{2}|[a-z]{2}))""")

    /** The first link of Google Maps' shortener in [text], or null. */
    fun find(text: String): String? = shortLink.find(text)?.value?.trimEnd('.', ',', ';', ':', ')', ']', '}', '>', '"', '\'')

    /** True for the addresses a redirect may lead to: the shortener and Google's own map and consent pages, over https. */
    fun mayFollow(url: String): Boolean {
        val uri = parse(url) ?: return false
        return uri.scheme.equals("https", ignoreCase = true) && uri.host?.lowercase()?.let(googleHost::matches) == true
    }

    internal fun parse(url: String): URI? =
        try {
            URI(url)
        } catch (_: URISyntaxException) {
            // Text that is no address; there is nothing to follow.
            null
        }
}

/** The answer of one address to a request: the address its redirect leads to, or null when it does not redirect or fails. */
fun interface RedirectSource {
    suspend fun redirectOf(url: String): String?
}

/** AL-05: the position a shared Google Maps short link leads to, found by following its redirects. */
class ShortLinkPosition(private val redirects: RedirectSource) {
    /** Null when [text] holds no short link, the link does not lead to a position, or the redirects fail. */
    suspend fun of(text: String): GeoPoint? {
        var url = ShortLinks.find(text) ?: return null
        repeat(MAX_REDIRECTS) {
            val location = redirects.redirectOf(url) ?: return null
            val next = absolute(url, location) ?: return null
            // A consent page of Google carries the address it continues to.
            val target = continueOf(next) ?: next
            PositionText.shared(target)?.let { return it }
            if (!ShortLinks.mayFollow(target)) return null
            url = target
        }
        return null
    }

    /** A redirect may name a path only; it is read against the address that sent it. */
    private fun absolute(base: String, location: String): String? =
        ShortLinks.parse(base)?.let { baseUri -> ShortLinks.parse(location)?.let { baseUri.resolve(it).toString() } }

    private fun continueOf(url: String): String? =
        ShortLinks.parse(url)?.rawQuery?.split('&')?.firstOrNull { it.startsWith("continue=") }
            ?.removePrefix("continue=")?.let { URLDecoder.decode(it, Charsets.UTF_8) }

    companion object {
        const val MAX_REDIRECTS = 5
    }
}
