package de.oswaldpitscheider.hivedirector.core.model.weather

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeCacheStore
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeWeatherSource
import de.oswaldpitscheider.hivedirector.core.testing.romeInstant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

// Rules from docs/02-features/growing-degree-sum.md, GD-09 to GD-16, GD-20.
class WeatherDownloaderTest {
    private val source = FakeWeatherSource()
    private val store = FakeCacheStore()
    private val log = FakeErrorLog()
    private val pauses = mutableListOf<Long>()
    private var now: Instant = romeInstant("2026-04-12", "10:00")
    // The steps of 5 days keep the tests of pausing, stopping and continuing small; GD-10 itself uses the default.
    private val downloader = WeatherDownloader(source, store, Clock { now }, log, stepDays = 5) { pauses += it }
    private val hundredDays = WeatherDownloader(source, store, Clock { now }, log) { pauses += it }

    private fun d(text: String) = LocalDate.parse(text)

    // 12 April 2026: yesterday is 11 April, the 101st day of the year, so 2 steps of at most 100 days.

    @Test
    fun `GD-10 a year in progress loads in steps of 100 days from 1 January to yesterday`() = runTest {
        val progress = mutableListOf<FetchProgress>()

        val outcome = hundredDays.fetch("S1", 2026) { progress += it }

        assertEquals(FetchOutcome.Completed(2), outcome)
        assertEquals(2, source.calls.size)
        assertEquals(FakeWeatherSource.Call("S1", d("2026-01-01"), d("2026-04-10")), source.calls.first())
        assertEquals(FakeWeatherSource.Call("S1", d("2026-04-11"), d("2026-04-11")), source.calls.last())
        assertTrue(source.calls.all { it.to.toEpochDay() - it.from.toEpochDay() < WeatherSource.MAX_DAYS })
        assertEquals((1..2).map { FetchProgress(it, 2) }, progress)
    }

    @Test
    fun `GD-10 a pause of one second lies between two requests and none before the first`() = runTest {
        val order = mutableListOf<String>()
        source.onCall = { order += "request" }
        val timed = WeatherDownloader(source, store, Clock { now }, log, stepDays = 5) { order += "pause $it" }

        timed.fetch("S1", 2026)

        assertEquals(listOf("request", "pause 1000", "request"), order.take(3))
        assertEquals(20, order.count { it == "pause 1000" })
        assertEquals(41, order.size)
    }

    @Test
    fun `GD-11 every step is kept before the next one is asked for`() = runTest {
        val held = mutableListOf<LocalDate?>()
        source.onCall = { held += store.cache.year("S1", 2026).fetchedThrough }

        downloader.fetch("S1", 2026)

        assertEquals(null, held.first())
        assertEquals(d("2026-01-05"), held[1])
        assertEquals(d("2026-01-10"), held[2])
        assertEquals(21, store.saved.map { it.year("S1", 2026).fetchedThrough }.distinct().size)
        assertEquals(d("2026-04-11"), store.cache.year("S1", 2026).fetchedThrough)
    }

    @Test
    fun `GD-05 and GD-11 today is never kept, the daily means are those of the days fetched`() = runTest {
        downloader.fetch("S1", 2026)

        val year = store.cache.year("S1", 2026)
        assertEquals(101, year.means.size)
        assertEquals(d("2026-04-11"), year.means.keys.max())
        assertEquals(10.0, year.means.getValue(d("2026-03-01")), 1e-9)
    }

    @Test
    fun `GD-11 the next opening continues with the days that are missing`() = runTest {
        source.failures[4] = WeatherResult.NoConnection("no connection")
        downloader.fetch("S1", 2026)
        source.calls.clear()
        source.failures.clear()

        val outcome = downloader.fetch("S1", 2026)

        assertEquals(FetchOutcome.Completed(18), outcome)
        assertEquals(d("2026-01-16"), source.calls.first().from)
        assertEquals(d("2026-04-11"), store.cache.year("S1", 2026).fetchedThrough)
    }

    @Test
    fun `GD-11 a day with too little data is not fetched again`() = runTest {
        source.thinDays += d("2026-02-03")
        downloader.fetch("S1", 2026)

        val year = store.cache.year("S1", 2026)
        assertFalse(d("2026-02-03") in year.means)
        assertEquals(100, year.means.size)
        now = now.plus(Duration.ofHours(30))
        source.calls.clear()
        downloader.fetch("S1", 2026)

        assertEquals(listOf(FakeWeatherSource.Call("S1", d("2026-04-12"), d("2026-04-12"))), source.calls)
    }

    @Test
    fun `GD-12 the first refusal stops the fetching without a retry and what arrived stays`() = runTest {
        source.failures[3] = WeatherResult.Refused("answered HTTP 429")

        val outcome = downloader.fetch("S1", 2026)

        val failure = WeatherResult.Refused("answered HTTP 429")
        assertEquals(FetchOutcome.Paused(failure, 2, 21), outcome)
        assertEquals(3, source.calls.size)
        assertEquals(d("2026-01-10"), store.cache.year("S1", 2026).fetchedThrough)
        assertEquals(10, store.cache.year("S1", 2026).means.size)
    }

    @Test
    fun `GD-12 no connection and other failures stop the fetching the same way`() = runTest {
        source.failures[2] = WeatherResult.NoConnection("no connection")
        val first = downloader.fetch("S1", 2026)
        source.failures.clear()
        source.failures[4] = WeatherResult.Failed("answered HTTP 500")
        val second = downloader.fetch("S1", 2026)

        assertEquals(FetchOutcome.Paused(WeatherResult.NoConnection("no connection"), 1, 21), first)
        assertEquals(FetchOutcome.Paused(WeatherResult.Failed("answered HTTP 500"), 1, 20), second)
        assertEquals(1 + 1 + 2, source.calls.size)
    }

    @Test
    fun `GD-20 a failure goes to the error log in the area weather with its reason and the step`() = runTest {
        source.failures[12] = WeatherResult.Refused("answered HTTP 429")
        downloader.fetch("S1", 2026)
        source.failures.clear()
        source.failures[13] = WeatherResult.NoConnection("no connection")
        downloader.fetch("S1", 2026, force = true)

        assertEquals(ErrorArea.WEATHER, log.problems[0].first)
        assertEquals("answered HTTP 429 at step 12 of 21", log.problems[0].second)
        assertEquals("no connection at step 1 of 10", log.problems[1].second)
        assertTrue(log.steps.any { it.startsWith("Weather data fetch started") })
        assertTrue(log.steps.any { it.startsWith("Weather data fetch ended") })
    }

    @Test
    fun `GD-13 reopening within an hour fetches nothing and force fetches the new days`() = runTest {
        now = romeInstant("2026-04-12", "23:50")
        downloader.fetch("S1", 2026)
        source.calls.clear()
        now = romeInstant("2026-04-13", "00:10")

        assertEquals(FetchOutcome.TooSoon, downloader.fetch("S1", 2026))
        assertTrue(source.calls.isEmpty())

        val forced = downloader.fetch("S1", 2026, force = true)

        assertEquals(FetchOutcome.Completed(1), forced)
        assertEquals(listOf(FakeWeatherSource.Call("S1", d("2026-04-12"), d("2026-04-12"))), source.calls)
    }

    @Test
    fun `GD-13 after an hour only the days after the last one held are fetched`() = runTest {
        now = romeInstant("2026-04-12", "09:00")
        downloader.fetch("S1", 2026)
        source.calls.clear()

        now = romeInstant("2026-04-12", "10:30")
        assertEquals(FetchOutcome.UpToDate, downloader.fetch("S1", 2026))
        assertTrue(source.calls.isEmpty())

        now = romeInstant("2026-04-14", "10:30")
        downloader.fetch("S1", 2026)

        assertEquals(listOf(FakeWeatherSource.Call("S1", d("2026-04-12"), d("2026-04-13"))), source.calls)
    }

    @Test
    fun `GD-14 an earlier year loads only when asked for it and the current year stays untouched`() = runTest {
        val outcome = downloader.fetch("S1", 2025)

        assertEquals(FetchOutcome.Completed(73), outcome)
        assertEquals(d("2025-01-01"), source.calls.first().from)
        assertEquals(d("2025-12-31"), source.calls.last().to)
        assertEquals(0, store.cache.year("S1", 2026).means.size)
        assertEquals(365, store.cache.year("S1", 2025).means.size)
    }

    @Test
    fun `GD-14 a complete year is never fetched again`() = runTest {
        downloader.fetch("S1", 2025)
        source.calls.clear()
        now = now.plus(Duration.ofDays(3))

        assertEquals(FetchOutcome.UpToDate, downloader.fetch("S1", 2025, force = true))
        assertTrue(source.calls.isEmpty())
    }

    @Test
    fun `GD-14 an earlier year that was stopped continues where it stopped`() = runTest {
        source.failures[2] = WeatherResult.NoConnection("no connection")
        downloader.fetch("S1", 2025)
        source.calls.clear()
        source.failures.clear()

        downloader.fetch("S1", 2025)

        assertEquals(d("2025-01-06"), source.calls.first().from)
    }

    @Test
    fun `GD-15 a year the cache does not keep and a future year are not fetched`() = runTest {
        assertEquals(FetchOutcome.OutOfRange, downloader.fetch("S1", 2023))
        assertEquals(FetchOutcome.OutOfRange, downloader.fetch("S1", 2027))
        assertTrue(source.calls.isEmpty())
    }

    @Test
    fun `GD-15 the cache keeps the current year and the two before and drops older years`() = runTest {
        val year = StationYear(mapOf(d("2022-01-01") to 1.0), d("2022-12-31"), null)
        store.cache = WeatherCache(
            years = mapOf("S1" to listOf(2022, 2023, 2024, 2025, 2026).associateWith { year }, "OLD" to mapOf(2021 to year)),
        )

        val kept = downloader.cache()

        assertEquals(setOf(2024, 2025, 2026), kept.years.getValue("S1").keys)
        assertFalse("OLD" in kept.years)
        assertEquals(kept, store.cache)
    }

    @Test
    fun `GD-15 a fetch in a new year deletes the older years`() = runTest {
        val year = StationYear(mapOf(d("2023-01-01") to 1.0), d("2023-12-31"), null)
        store.cache = WeatherCache(years = mapOf("S1" to mapOf(2023 to year, 2025 to year)))

        downloader.fetch("S1", 2026)

        assertEquals(setOf(2025, 2026), store.cache.years.getValue("S1").keys)
    }

    @Test
    fun `GD-16 delete all removes the cache and the list of stations`() = runTest {
        source.stationAnswer = WeatherResult.Success(listOf(station("A")))
        downloader.stations()
        downloader.fetch("S1", 2026)

        downloader.deleteAll()

        assertEquals(1, store.cleared)
        assertEquals(WeatherCache.EMPTY, downloader.cache())
    }

    private fun station(code: String) = WeatherStation(code, "de $code", "it $code", "en $code", 46.5, 11.3)

    @Test
    fun `GD-09 the list of stations is fetched once and kept for 30 days`() = runTest {
        source.stationAnswer = WeatherResult.Success(listOf(station("A")))

        val first = downloader.stations()
        now = now.plus(Duration.ofDays(29))
        val second = downloader.stations()

        assertEquals(1, source.stationCalls)
        assertEquals(listOf(station("A")), first.stations)
        assertEquals(second, StationList(listOf(station("A")), romeInstant("2026-04-12", "10:00"), null))
    }

    @Test
    fun `GD-09 after 30 days the list is fetched again and force fetches it at once`() = runTest {
        source.stationAnswer = WeatherResult.Success(listOf(station("A")))
        downloader.stations()
        source.stationAnswer = WeatherResult.Success(listOf(station("A"), station("B")))
        now = now.plus(Duration.ofDays(30))

        assertEquals(2, downloader.stations().stations.size)
        assertEquals(2, source.stationCalls)
        downloader.stations(force = true)
        assertEquals(3, source.stationCalls)
    }

    @Test
    fun `GD-09 without a connection an old list is shown with the failure and no list gives the failure`() = runTest {
        source.stationAnswer = WeatherResult.NoConnection("no connection")

        val empty = downloader.stations()
        assertTrue(empty.stations.isEmpty())
        assertNull(empty.fetchedAt)
        assertEquals(WeatherResult.NoConnection("no connection"), empty.failure)
        assertEquals(ErrorArea.WEATHER, log.problems.last().first)

        source.stationAnswer = WeatherResult.Success(listOf(station("A")))
        downloader.stations()
        now = now.plus(Duration.ofDays(40))
        source.stationAnswer = WeatherResult.NoConnection("no connection")
        val old = downloader.stations()

        assertEquals(listOf(station("A")), old.stations)
        assertEquals(romeInstant("2026-04-12", "10:00"), old.fetchedAt)
        assertEquals(WeatherResult.NoConnection("no connection"), old.failure)
    }
}
