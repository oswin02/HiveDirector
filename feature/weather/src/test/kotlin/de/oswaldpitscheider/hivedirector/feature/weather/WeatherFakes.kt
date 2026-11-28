package de.oswaldpitscheider.hivedirector.feature.weather

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Measurement
import de.oswaldpitscheider.hivedirector.core.model.weather.StationMeasurements
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheStore
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

val ROME: ZoneId = ZoneId.of("Europe/Rome")

/** Answers every day in range with 144 measurements of [celsius]; [thinDays] get only 100; [failures] by call number. */
class FakeWeatherSource : WeatherSource {
    data class Call(val code: String, val from: LocalDate, val to: LocalDate)

    val calls = mutableListOf<Call>()
    var stationAnswer: WeatherResult<List<WeatherStation>> = WeatherResult.Success(emptyList())
    var stationCalls = 0
    val failures = mutableMapOf<Int, WeatherResult.Failure>()
    val thinDays = mutableSetOf<LocalDate>()
    var celsius = 10.0
    var onCall: (Int) -> Unit = {}

    override suspend fun stations(): WeatherResult<List<WeatherStation>> {
        stationCalls++
        return stationAnswer
    }

    override suspend fun measurements(code: String, from: LocalDate, to: LocalDate): WeatherResult<StationMeasurements> {
        calls += Call(code, from, to)
        onCall(calls.size)
        failures[calls.size]?.let { return it }
        val list = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.flatMap { day ->
            val count = if (day in thinDays) 100 else 144
            (0 until count).map { Measurement(day.atStartOfDay(ROME).toInstant().plusSeconds(600L * it), celsius) }
        }.toList()
        return WeatherResult.Success(StationMeasurements(list, 600))
    }
}

class FakeCacheStore(var cache: WeatherCache = WeatherCache.EMPTY) : WeatherCacheStore {
    var cleared = 0

    override suspend fun load() = cache

    override suspend fun save(cache: WeatherCache) {
        this.cache = cache
    }

    override suspend fun clear() {
        cleared++
        cache = WeatherCache.EMPTY
    }
}

class MutableClock(var now: Instant) : Clock {
    override fun now(): Instant = now
}

fun station(code: String, de: String, lat: Double = 46.5, lon: Double = 11.35, it: String = de, en: String = de) =
    WeatherStation(code, de, it, en, lat, lon)
