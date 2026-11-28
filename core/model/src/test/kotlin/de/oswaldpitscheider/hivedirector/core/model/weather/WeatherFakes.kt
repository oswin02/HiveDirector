package de.oswaldpitscheider.hivedirector.core.model.weather

import de.oswaldpitscheider.hivedirector.core.model.Measurement
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLogContent
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

val ROME: ZoneId = ZoneId.of("Europe/Rome")

/** Answers every day in range with 144 measurements of [celsius]; [thinDays] get only 100, [failures] by call number. */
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
    val saved = mutableListOf<WeatherCache>()
    var cleared = 0

    override suspend fun load() = cache

    override suspend fun save(cache: WeatherCache) {
        this.cache = cache
        saved += cache
    }

    override suspend fun clear() {
        cleared++
        cache = WeatherCache.EMPTY
    }
}

class RecordingErrorLog : ErrorLog {
    val errors = mutableListOf<Pair<ErrorArea, Throwable>>()
    val problems = mutableListOf<Pair<ErrorArea, String>>()
    val steps = mutableListOf<String>()
    override val content = MutableStateFlow(ErrorLogContent.EMPTY)

    override fun error(area: ErrorArea, error: Throwable) {
        errors += area to error
    }

    override fun problem(area: ErrorArea, description: String) {
        problems += area to description
    }

    override fun step(action: String) {
        steps += action
    }

    override suspend fun clear() = Unit
}

fun romeInstant(date: String, time: String): Instant =
    java.time.LocalDateTime.parse("${date}T$time").atZone(ROME).toInstant()
