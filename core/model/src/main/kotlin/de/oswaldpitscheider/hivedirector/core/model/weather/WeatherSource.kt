package de.oswaldpitscheider.hivedirector.core.model.weather

import de.oswaldpitscheider.hivedirector.core.model.Measurement
import java.time.LocalDate
import java.time.ZoneId

/** A weather station of the Open Data Hub (GD-07). The names are in the three languages of the app. */
data class WeatherStation(
    val code: String,
    val nameDe: String,
    val nameIt: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double,
)

/** The measurements of a station for a range of days and the period between two of them in seconds (GD-04). */
data class StationMeasurements(val measurements: List<Measurement>, val periodSeconds: Int)

/** The answer of the weather source: a value, or why there is none (GD-12). */
sealed interface WeatherResult<out T> {
    data class Success<T>(val value: T) : WeatherResult<T>

    sealed interface Failure : WeatherResult<Nothing> {
        /** What went wrong, for the error log (GD-20); never with content of records. */
        val reason: String
    }

    /** The source refuses the request: HTTP 429 or the answer that the limit is exceeded. */
    data class Refused(override val reason: String) : Failure

    /** The source cannot be reached. */
    data class NoConnection(override val reason: String) : Failure

    /** Any other failure, also an answer that cannot be read. */
    data class Failed(override val reason: String) : Failure
}

/** Where the temperatures come from (ADR 0100). The days are days in Europe/Rome. */
interface WeatherSource {
    /** The stations that can be chosen. */
    suspend fun stations(): WeatherResult<List<WeatherStation>>

    /** The measurements of [code] from [from] to [to], both included; at most [MAX_DAYS] days. */
    suspend fun measurements(code: String, from: LocalDate, to: LocalDate): WeatherResult<StationMeasurements>

    companion object {
        /** The Open Data Hub answers at most 100 days per request that names the app's website (GD-10, GD-19). */
        const val MAX_DAYS = 100

        /** The zone of the days of the source, which also tells the current year. */
        val ZONE: ZoneId = ZoneId.of("Europe/Rome")
    }
}
