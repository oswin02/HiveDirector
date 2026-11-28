package de.oswaldpitscheider.hivedirector.core.data.weather

import de.oswaldpitscheider.hivedirector.core.model.Measurement
import de.oswaldpitscheider.hivedirector.core.model.weather.StationMeasurements
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Reads the answers of the Open Data Hub (ADR 0100), defensively: an entry that lacks something is left out, an answer
 * that has not the expected shape throws [IllegalArgumentException].
 */
internal object OpenDataHubJson {
    private const val ORIGIN = "SIAG"
    private const val DEFAULT_PERIOD_SECONDS = 600
    private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSS]Z")

    /** The active stations of the province. Whether one measures the air temperature shows at its first fetch. */
    fun stations(text: String): List<WeatherStation> {
        val stations = Json.parseToJsonElement(text).jsonObject["data"].obj("MeteoStation").obj("stations")
            ?: throw IllegalArgumentException("no stations in the answer")
        return stations.values.mapNotNull { (it as? JsonObject)?.let(::station) }
    }

    private fun station(entry: JsonObject): WeatherStation? {
        if (entry.text("sorigin") != ORIGIN || (entry["sactive"] as? JsonPrimitive)?.booleanOrNull != true) return null
        val code = entry.text("scode") ?: return null
        val position = entry["scoordinate"] as? JsonObject ?: return null
        val longitude = (position["x"] as? JsonPrimitive)?.doubleOrNull ?: return null
        val latitude = (position["y"] as? JsonPrimitive)?.doubleOrNull ?: return null
        val names = entry["smetadata"] as? JsonObject
        val fallback = entry.text("sname") ?: code
        return WeatherStation(
            code = code,
            nameDe = names?.text("name_de") ?: fallback,
            nameIt = names?.text("name_it") ?: fallback,
            nameEn = names?.text("name_en") ?: fallback,
            latitude = latitude,
            longitude = longitude,
        )
    }

    fun measurements(text: String): StationMeasurements {
        val data = Json.parseToJsonElement(text).jsonObject["data"] as? JsonArray
            ?: throw IllegalArgumentException("no data in the answer")
        val periods = mutableListOf<Int>()
        val measurements = data.mapNotNull { element ->
            val entry = element as? JsonObject ?: return@mapNotNull null
            val value = (entry["mvalue"] as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val time = entry.text("mvalidtime")?.let { runCatching { OffsetDateTime.parse(it, TIME).toInstant() }.getOrNull() }
                ?: return@mapNotNull null
            (entry["mperiod"] as? JsonPrimitive)?.intOrNull?.takeIf { it > 0 }?.let(periods::add)
            Measurement(time, value)
        }
        val period = periods.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: DEFAULT_PERIOD_SECONDS
        return StationMeasurements(measurements, period)
    }

    private fun JsonObject.text(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun JsonElement?.obj(name: String): JsonObject? = (this as? JsonObject)?.get(name) as? JsonObject
}
