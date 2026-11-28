package de.oswaldpitscheider.hivedirector.core.model.weather

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate

/** The JSON of the cache file (ADR 0101): per station and year the daily means, no measurements. */
object WeatherCacheCodec {
    fun encode(cache: WeatherCache): String = JsonObject(
        mapOf(
            "stations" to JsonArray(
                cache.stations.map {
                    JsonObject(
                        mapOf(
                            "code" to JsonPrimitive(it.code),
                            "nameDe" to JsonPrimitive(it.nameDe),
                            "nameIt" to JsonPrimitive(it.nameIt),
                            "nameEn" to JsonPrimitive(it.nameEn),
                            "latitude" to JsonPrimitive(it.latitude),
                            "longitude" to JsonPrimitive(it.longitude),
                        ),
                    )
                },
            ),
            "stationsFetchedAt" to (cache.stationsFetchedAt?.let { JsonPrimitive(it.toString()) } ?: JsonNull),
            "years" to JsonObject(
                cache.years.mapValues { (_, byYear) ->
                    JsonObject(
                        byYear.mapKeys { it.key.toString() }.mapValues { (_, year) ->
                            JsonObject(
                                mapOf(
                                    "fetchedThrough" to (year.fetchedThrough?.let { JsonPrimitive(it.toString()) } ?: JsonNull),
                                    "checkedAt" to (year.checkedAt?.let { JsonPrimitive(it.toString()) } ?: JsonNull),
                                    "means" to JsonObject(
                                        year.means.mapKeys { it.key.toString() }.mapValues { JsonPrimitive(it.value) },
                                    ),
                                ),
                            )
                        },
                    )
                },
            ),
        ),
    ).toString()

    /** Null when the text is not a cache file. */
    fun decode(text: String): WeatherCache? = try {
        val root = Json.parseToJsonElement(text).jsonObject
        WeatherCache(
            stations = root.getValue("stations").jsonArray.map {
                val station = it.jsonObject
                WeatherStation(
                    code = station.getValue("code").jsonPrimitive.content,
                    nameDe = station.getValue("nameDe").jsonPrimitive.content,
                    nameIt = station.getValue("nameIt").jsonPrimitive.content,
                    nameEn = station.getValue("nameEn").jsonPrimitive.content,
                    latitude = station.getValue("latitude").jsonPrimitive.double,
                    longitude = station.getValue("longitude").jsonPrimitive.double,
                )
            },
            stationsFetchedAt = root.getValue("stationsFetchedAt").instantOrNull(),
            years = root.getValue("years").jsonObject.mapValues { (_, byYear) ->
                byYear.jsonObject.mapKeys { it.key.toInt() }.mapValues { (_, value) ->
                    val year = value.jsonObject
                    StationYear(
                        means = year.getValue("means").jsonObject
                            .mapKeys { LocalDate.parse(it.key) }
                            .mapValues { it.value.jsonPrimitive.double },
                        fetchedThrough = year.getValue("fetchedThrough").textOrNull()?.let(LocalDate::parse),
                        checkedAt = year.getValue("checkedAt").instantOrNull(),
                    )
                }
            },
        )
    } catch (_: Exception) {
        // Not a cache file: the caller starts with an empty cache and tells the error log.
        null
    }

    private fun kotlinx.serialization.json.JsonElement.textOrNull(): String? =
        if (this is JsonNull) null else jsonPrimitive.content

    private fun kotlinx.serialization.json.JsonElement.instantOrNull(): Instant? = textOrNull()?.let(Instant::parse)
}
