package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.weather.StationMeasurements
import de.oswaldpitscheider.hivedirector.core.model.weather.StationYear
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheStore
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import java.time.Instant
import java.time.LocalDate

/** Counts what is asked of the weather source; the map must ask nothing (AM-16). */
class CountingWeatherSource : WeatherSource {
    var calls = 0

    override suspend fun stations(): WeatherResult<List<WeatherStation>> {
        calls++
        return WeatherResult.Failed("the map must not ask")
    }

    override suspend fun measurements(code: String, from: LocalDate, to: LocalDate): WeatherResult<StationMeasurements> {
        calls++
        return WeatherResult.Failed("the map must not ask")
    }
}

class HeldCache(var cache: WeatherCache) : WeatherCacheStore {
    override suspend fun load() = cache

    override suspend fun save(cache: WeatherCache) {
        this.cache = cache
    }

    override suspend fun clear() {
        cache = WeatherCache.EMPTY
    }
}

/** Bozen, with days held and an apiary next to it; Lana; Brixen; far Sterzing, Schlanders and Meran. */
class StationMapFakes {
    private fun station(code: String, de: String, italian: String, latitude: Double, longitude: Double) =
        WeatherStation(code, de, italian, de, latitude, longitude)

    val stations = listOf(
        station("S1", "Bozen", "Bolzano", 46.50, 11.35),
        station("S2", "Lana", "Lana", 46.60, 11.15),
        station("S3", "Sterzing", "Vipiteno", 46.89, 11.43),
        station("S4", "Brixen", "Bressanone", 46.72, 11.65),
        station("S5", "Schlanders", "Silandro", 46.63, 10.77),
        station("S6", "Meran", "Merano", 46.67, 11.16),
    )
    private val day = LocalDate.of(2026, 6, 9)
    val source = CountingWeatherSource()
    val store = HeldCache(
        // An old list: the choice would renew it, the map must not (AM-16).
        WeatherCache(stations = stations, stationsFetchedAt = Instant.parse("2025-01-01T00:00:00Z"))
            .withYear("S1", 2026, StationYear(means = mapOf(day to 12.5), fetchedThrough = day)),
    )
    val apiary = apiary("Bergwiese").copy(latitude = 46.52, longitude = 11.35)
    val apiaries = FakeApiaryRepository().also { it.apiaries.value = listOf(apiary, apiary("Ohne Position")) }
    val map = MapFakes()
    private val clock = Clock { Instant.parse("2026-06-10T10:00:00Z") }

    fun viewModel(language: String = "de") = StationMapViewModel(
        language,
        WeatherDownloader(source, store, clock, map.errors) {},
        apiaries,
        map.settings,
        map.session(),
        clock,
    )
}
