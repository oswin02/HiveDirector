package de.oswaldpitscheider.hivedirector.core.model.weather

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DailyMeans
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How far a fetch is (GD-10): the steps done of the steps in all. */
data class FetchProgress(val stepsDone: Int, val stepsTotal: Int)

sealed interface FetchOutcome {
    /** Nothing is missing. */
    data object UpToDate : FetchOutcome

    /** The last fetch was less than an hour ago (GD-13). */
    data object TooSoon : FetchOutcome

    /** The year is not one the cache keeps (GD-15) or lies in the future. */
    data object OutOfRange : FetchOutcome

    data class Completed(val steps: Int) : FetchOutcome

    /** GD-12: stopped at a failure; what arrived stays. */
    data class Paused(val failure: WeatherResult.Failure, val stepsDone: Int, val stepsTotal: Int) : FetchOutcome
}

/** The list of stations, with the time it was fetched and the failure of the last try, if any (GD-09). */
data class StationList(
    val stations: List<WeatherStation>,
    val fetchedAt: Instant?,
    val failure: WeatherResult.Failure?,
)

/**
 * Fetches the weather data in steps and keeps it (GD-09 to GD-16, GD-20, ADR 0100, ADR 0101). It asks one request
 * after the other, keeps every step before it asks the next, stops at the first failure and never repeats a request
 * on its own. A coroutine that is cancelled stops between two steps; what arrived stays.
 */
class WeatherDownloader(
    private val source: WeatherSource,
    private val store: WeatherCacheStore,
    private val clock: Clock,
    private val errorLog: ErrorLog,
    /** Days asked for per request (GD-10); a test passes a small number to test the steps with little data. */
    private val stepDays: Int = WeatherSource.MAX_DAYS,
    /** Waits the given milliseconds between two requests (GD-10); a test passes a fake. */
    private val pause: suspend (Long) -> Unit,
) {
    /** GD-09: the list is kept for 30 days; [force] fetches it now. An old list stays when the fetch fails. */
    suspend fun stations(force: Boolean = false): StationList {
        val cache = cache()
        val now = clock.now()
        val fetchedAt = cache.stationsFetchedAt
        val fresh = fetchedAt != null && Duration.between(fetchedAt, now) < STATIONS_MAX_AGE
        if (fresh && !force) return StationList(cache.stations, fetchedAt, null)
        return when (val answer = source.stations()) {
            is WeatherResult.Success -> {
                store.save(cache.copy(stations = answer.value, stationsFetchedAt = now))
                StationList(answer.value, now, null)
            }
            is WeatherResult.Failure -> {
                errorLog.problem(ErrorArea.WEATHER, "${answer.reason} when fetching the list of stations")
                StationList(cache.stations, fetchedAt, answer)
            }
        }
    }

    /**
     * Loads the days of [year] of station [code] that are missing, from 1 January up to yesterday, in steps of at most
     * [stepDays] days, 100 by default (GD-10). The current year is fetched at most once an hour unless [force] (GD-13); an earlier year only
     * when the caller asks for it (GD-14), and a complete year never again.
     */
    suspend fun fetch(
        code: String,
        year: Int,
        force: Boolean = false,
        onProgress: (FetchProgress) -> Unit = {},
    ): FetchOutcome {
        val now = clock.now()
        val today = now.atZone(ROME).toLocalDate()
        if (year > today.year || year < today.year - WeatherCache.KEPT_YEARS + 1) return FetchOutcome.OutOfRange

        var cache = cache()
        val held = cache.year(code, year)
        val first = held.fetchedThrough?.plusDays(1) ?: LocalDate.of(year, 1, 1)
        val last = minOf(LocalDate.of(year, 12, 31), today.minusDays(1))
        if (first.isAfter(last)) return FetchOutcome.UpToDate
        val checkedAt = held.checkedAt
        if (year == today.year && !force && checkedAt != null && Duration.between(checkedAt, now) < MIN_INTERVAL) {
            return FetchOutcome.TooSoon
        }

        val days = (last.toEpochDay() - first.toEpochDay() + 1).toInt()
        val total = (days + stepDays - 1) / stepDays
        errorLog.step(Steps.weatherFetchStarted(year))
        var from = first
        for (step in 1..total) {
            if (step > 1) pause(PAUSE_MILLIS)
            val to = minOf(from.plusDays(stepDays - 1L), last)
            when (val answer = source.measurements(code, from, to)) {
                is WeatherResult.Failure -> {
                    errorLog.problem(ErrorArea.WEATHER, "${answer.reason} at step $step of $total")
                    errorLog.step(Steps.weatherFetchEnded("paused at step $step of $total"))
                    return FetchOutcome.Paused(answer, step - 1, total)
                }
                is WeatherResult.Success -> {
                    val means = DailyMeans.of(answer.value.measurements, answer.value.periodSeconds)
                        .filterKeys { !it.isBefore(from) && !it.isAfter(to) }
                    val current = cache.year(code, year)
                    cache = cache.withYear(code, year, current.copy(means = current.means + means, fetchedThrough = to))
                    store.save(cache)
                    onProgress(FetchProgress(step, total))
                }
            }
            from = to.plusDays(1)
        }
        cache = cache.withYear(code, year, cache.year(code, year).copy(checkedAt = now))
        store.save(cache)
        errorLog.step(Steps.weatherFetchEnded("$total steps"))
        return FetchOutcome.Completed(total)
    }

    /** What is held now, with older years already dropped (GD-15). */
    suspend fun cache(): WeatherCache {
        val loaded = store.load()
        val pruned = loaded.pruned(clock.now().atZone(ROME).year)
        if (pruned != loaded) store.save(pruned)
        return pruned
    }

    /** GD-16: deletes the cache and the list of stations. */
    suspend fun deleteAll() = store.clear()

    private companion object {
        val ROME: ZoneId = ZoneId.of("Europe/Rome")
        val STATIONS_MAX_AGE: Duration = Duration.ofDays(30)
        val MIN_INTERVAL: Duration = Duration.ofHours(1)
        const val PAUSE_MILLIS = 1_000L
    }
}
