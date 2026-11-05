package de.oswaldpitscheider.hivedirector.core.data.network

import de.oswaldpitscheider.hivedirector.core.model.calculation.Redirect
import de.oswaldpitscheider.hivedirector.core.model.calculation.RedirectSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/**
 * Asks an address once and reads where its redirect leads, without following it and without reading the page (AL-05,
 * ADR 0052). It sends only a plain `User-Agent` naming the app, no cookies and no data of the beekeeper. What went wrong
 * is returned, so the caller writes it to the error log once, with the whole look-up (ER-01).
 */
class HttpRedirectSource(private val timeoutMillis: Int) : RedirectSource {
    @Inject
    constructor() : this(TIMEOUT_MILLIS)

    override suspend fun redirectOf(url: String): Redirect = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = timeoutMillis
                connection.readTimeout = timeoutMillis
                connection.setRequestProperty("User-Agent", USER_AGENT)
                val status = connection.responseCode
                val location = if (status in REDIRECTS) connection.getHeaderField("Location") else null
                if (location != null) Redirect.To(location) else Redirect.None(status)
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            // Returned, not lost: the caller writes the cause to the error log with the look-up that failed.
            Redirect.Unreachable(e.javaClass.simpleName)
        }
    }

    companion object {
        const val TIMEOUT_MILLIS = 10_000
        const val USER_AGENT = "HiveDirector"
        private val REDIRECTS = 300..399
    }
}
