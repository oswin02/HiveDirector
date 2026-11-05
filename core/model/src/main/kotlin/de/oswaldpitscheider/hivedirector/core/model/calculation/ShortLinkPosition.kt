package de.oswaldpitscheider.hivedirector.core.model.calculation

import java.net.URI
import java.net.URISyntaxException
import kotlinx.coroutines.delay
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

/** What one request to an address answered (AL-05). */
sealed interface Redirect {
    /** The address answered with a redirect to [location]. */
    data class To(val location: String) : Redirect

    /** The address answered, but not with a redirect, or without saying where to; [status] is the HTTP status. */
    data class None(val status: Int) : Redirect

    /** No answer: no connection or a time-out; [cause] is the class name of the exception, for the error log. */
    data class Unreachable(val cause: String) : Redirect
}

/** Asks an address once, without following its redirect. */
fun interface RedirectSource {
    suspend fun redirectOf(url: String): Redirect
}

/** The result of looking up a shared short link. */
sealed interface ShortLinkLookup {
    data class Found(val point: GeoPoint) : ShortLinkLookup

    /** [reason] says what stopped the look-up, with no address of a place in it; it goes to the error log. */
    data class Failed(val reason: String) : ShortLinkLookup
}

/** AL-05: the position a shared Google Maps short link leads to, found by following its redirects. */
class ShortLinkPosition(private val redirects: RedirectSource, private val retryDelayMillis: Long = RETRY_DELAY_MILLIS) {
    /**
     * Follows the redirects of the short link in [text]. A link just made may not be known yet, so a first step that
     * answers without a redirect is asked once more after a short while.
     */
    suspend fun of(text: String): ShortLinkLookup {
        var url = ShortLinks.find(text) ?: return ShortLinkLookup.Failed("no short link in the text")
        for (step in 1..MAX_REDIRECTS) {
            var answer = redirects.redirectOf(url)
            var twice = false
            if (step == 1 && answer is Redirect.None) {
                delay(retryDelayMillis)
                answer = redirects.redirectOf(url)
                twice = true
            }
            val location = when (answer) {
                is Redirect.To -> answer.location
                is Redirect.None -> return ShortLinkLookup.Failed("answered HTTP ${answer.status} at step $step" + if (twice) ", twice" else "")
                is Redirect.Unreachable -> return ShortLinkLookup.Failed("no connection at step $step (${answer.cause})")
            }
            val next = absolute(url, location) ?: return ShortLinkLookup.Failed("redirect address not readable at step $step")
            // A consent page of Google carries the address it continues to.
            val target = continueOf(next) ?: next
            PositionText.shared(target)?.let { return ShortLinkLookup.Found(it) }
            if (!ShortLinks.mayFollow(target)) {
                return ShortLinkLookup.Failed("redirect to ${ShortLinks.parse(target)?.host ?: "an unreadable address"} not followed at step $step")
            }
            url = target
        }
        return ShortLinkLookup.Failed("no position after $MAX_REDIRECTS redirects")
    }

    /** A redirect may name a path only; it is read against the address that sent it. */
    private fun absolute(base: String, location: String): String? =
        ShortLinks.parse(base)?.let { baseUri -> ShortLinks.parse(location)?.let { baseUri.resolve(it).toString() } }

    private fun continueOf(url: String): String? =
        ShortLinks.parse(url)?.rawQuery?.split('&')?.firstOrNull { it.startsWith("continue=") }
            ?.removePrefix("continue=")?.let { URLDecoder.decode(it, Charsets.UTF_8) }

    companion object {
        const val MAX_REDIRECTS = 5
        const val RETRY_DELAY_MILLIS = 2_000L
    }
}
