package de.oswaldpitscheider.hivedirector.feature.settings

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.weather.StationMeasurements
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheStore
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.LocalDate

// GD-16: "Delete downloaded weather data" deletes the cache and the list of stations after a confirmation.
class WeatherDataViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private class Store(var cache: WeatherCache) : WeatherCacheStore {
        override suspend fun load() = cache
        override suspend fun save(cache: WeatherCache) { this.cache = cache }
        override suspend fun clear() { cache = WeatherCache.EMPTY }
    }

    private val source = object : WeatherSource {
        override suspend fun stations(): WeatherResult<List<WeatherStation>> = WeatherResult.Success(emptyList())
        override suspend fun measurements(code: String, from: LocalDate, to: LocalDate): WeatherResult<StationMeasurements> =
            WeatherResult.Success(StationMeasurements(emptyList(), 600))
    }
    private val held = WeatherCache(
        stations = listOf(WeatherStation("S1", "Bozen", "Bolzano", "Bolzano", 46.5, 11.35)),
        stationsFetchedAt = Instant.parse("2026-06-01T10:00:00Z"),
    )
    private val store = Store(held)

    private fun viewModel() =
        WeatherDataViewModel(WeatherDownloader(source, store, Clock { Instant.parse("2026-06-10T10:00:00Z") }, FakeErrorLog()) {})

    @Test
    fun `GD-16 nothing is deleted before the confirmation`() = runTest {
        val vm = viewModel()

        vm.ask()
        assertTrue(vm.confirming.value)
        assertEquals(held, store.cache)

        vm.cancel()
        assertFalse(vm.confirming.value)
        assertEquals(held, store.cache)
    }

    @Test
    fun `GD-16 confirming deletes the cache and the list of stations`() = runTest {
        val vm = viewModel()

        vm.ask()
        vm.confirm()

        assertEquals(WeatherCache.EMPTY, store.cache)
        assertFalse(vm.confirming.value)
        assertTrue(vm.deleted.value)
    }
}
