package de.oswaldpitscheider.hivedirector.core.data.network

import de.oswaldpitscheider.hivedirector.core.model.calculation.RedirectSource
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/**
 * Asks an address once and reads where its redirect leads, without following it and without reading the page (AL-05,
 * ADR 0052). It sends only a plain `User-Agent` naming the app, no cookies and no data of the beekeeper.
 */
class HttpRedirectSource(private val log: ErrorLog, private val timeoutMillis: Int) : RedirectSource {
    @Inject
    constructor(log: ErrorLog) : this(log, TIMEOUT_MILLIS)

    override suspend fun redirectOf(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = timeoutMillis
                connection.readTimeout = timeoutMillis
                connection.setRequestProperty("User-Agent", USER_AGENT)
                if (connection.responseCode in REDIRECTS) connection.getHeaderField("Location") else null
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            // Without a connection the beekeeper gets the message with the way to copy the coordinates; the log keeps no address.
            log.problem(ErrorArea.SHORT_LINK, "Short link not reached: ${e.javaClass.simpleName}")
            null
        }
    }

    companion object {
        const val TIMEOUT_MILLIS = 10_000
        const val USER_AGENT = "HiveDirector"
        private val REDIRECTS = 300..399
    }
}
