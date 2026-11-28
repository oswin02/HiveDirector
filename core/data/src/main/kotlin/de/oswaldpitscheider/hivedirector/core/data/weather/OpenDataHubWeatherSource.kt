package de.oswaldpitscheider.hivedirector.core.data.weather

import de.oswaldpitscheider.hivedirector.core.model.weather.StationMeasurements
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * The temperatures of the Open Data Hub (ADR 0100). A request holds only the station code, the dates, a plain
 * `User-Agent` that names the app and the app's website as `Referer`: no cookie, no key, no data of the beekeeper (GD-19). What went wrong is returned,
 * so the caller writes it to the error log once, with the step that failed (GD-20).
 */
class OpenDataHubWeatherSource(private val baseUrl: String, private val timeoutMillis: Int) : WeatherSource {
    @Inject
    constructor() : this(BASE_URL, TIMEOUT_MILLIS)

    override suspend fun stations(): WeatherResult<List<WeatherStation>> =
        get("$baseUrl/v2/tree/MeteoStation/air-temperature/latest?limit=-1", OpenDataHubJson::stations)

    override suspend fun measurements(code: String, from: LocalDate, to: LocalDate): WeatherResult<StationMeasurements> {
        if (to.toEpochDay() - from.toEpochDay() >= WeatherSource.MAX_DAYS) {
            return WeatherResult.Failed("more than ${WeatherSource.MAX_DAYS} days asked for")
        }
        // The Hub counts in UTC; the days of the beekeeper are days in Rome, so the range runs from the start of the
        // first Rome day to the start of the day after the last one. A request of 100 days spans at most 2,401 hours, which
        // the Hub accepts as 100 days (checked 2026-11-28 for the autumn day of 25 hours).
        val start = from.atStartOfDay(ROME).toInstant().atOffset(ZoneOffset.UTC).format(INSTANT)
        val end = to.plusDays(1).atStartOfDay(ROME).toInstant().atOffset(ZoneOffset.UTC).format(INSTANT)
        val where = URLEncoder.encode("scode.eq.\"$code\"", "UTF-8")
        val url = "$baseUrl/v2/flat/MeteoStation/air-temperature/$start/$end" +
            "?limit=-1&where=$where&select=mvalue,mperiod,mvalidtime"
        return get(url, OpenDataHubJson::measurements)
    }

    private suspend fun <T> get(url: String, parse: (String) -> T): WeatherResult<T> = withContext(Dispatchers.IO) {
        try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = timeoutMillis
                connection.readTimeout = timeoutMillis
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Referer", REFERER)
                val status = connection.responseCode
                val body = (if (status < 400) connection.inputStream else connection.errorStream)
                    ?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
                when {
                    status == 429 -> WeatherResult.Refused("answered HTTP 429")
                    LIMIT_MESSAGE.containsMatchIn(body) -> WeatherResult.Refused("date range limit exceeded")
                    status != 200 -> WeatherResult.Failed("answered HTTP $status")
                    else -> readAnswer(body, parse)
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: IOException) {
            // Returned, not lost: the caller writes the cause to the error log with the step that failed.
            WeatherResult.NoConnection("no connection (${e.javaClass.simpleName})")
        }
    }

    private fun <T> readAnswer(body: String, parse: (String) -> T): WeatherResult<T> = try {
        WeatherResult.Success(parse(body))
    } catch (e: IllegalArgumentException) {
        // Returned like the other failures; the serialization errors are IllegalArgumentExceptions too.
        WeatherResult.Failed("unreadable answer (${e.javaClass.simpleName})")
    }

    companion object {
        const val BASE_URL = "https://mobility.api.opendatahub.com"
        const val TIMEOUT_MILLIS = 20_000
        const val USER_AGENT = "HiveDirector"

        /** The app's website: the Hub asks for it and then allows 100 days per request (GD-19, ADR 0100). */
        const val REFERER = "https://hivedirector.app"
        private val ROME: ZoneId = ZoneId.of("Europe/Rome")
        private val INSTANT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'+0000'")
        private val LIMIT_MESSAGE = Regex("date range limit", RegexOption.IGNORE_CASE)
    }
}
