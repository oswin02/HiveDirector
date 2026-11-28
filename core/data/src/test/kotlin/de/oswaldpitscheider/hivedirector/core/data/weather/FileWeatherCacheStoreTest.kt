package de.oswaldpitscheider.hivedirector.core.data.weather

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.weather.StationYear
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCacheCodec
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

// GD-15, GD-16: the cache is a file of its own, never part of the database or the sync.
class FileWeatherCacheStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val log = FakeErrorLog()
    private val file get() = java.io.File(folder.root, "weather-cache.json")
    private val sample = WeatherCache(
        years = mapOf("A1" to mapOf(2026 to StationYear(mapOf(LocalDate.parse("2026-01-01") to 1.5), LocalDate.parse("2026-01-01")))),
    )

    @Test
    fun `GD-15 the cache is kept in the file and read again`() = runTest {
        FileWeatherCacheStore(file, log).save(sample)

        assertEquals(sample, FileWeatherCacheStore(file, log).load())
    }

    @Test
    fun `GD-15 without a file the cache is empty and nothing is reported`() = runTest {
        assertEquals(WeatherCache.EMPTY, FileWeatherCacheStore(file, log).load())
        assertTrue(log.problems.isEmpty())
    }

    @Test
    fun `GD-15 an unreadable file is replaced with an empty cache and reported`() = runTest {
        file.writeText("{ this is not a cache")

        assertEquals(WeatherCache.EMPTY, FileWeatherCacheStore(file, log).load())

        assertEquals(WeatherCache.EMPTY, WeatherCacheCodec.decode(file.readText()))
        assertEquals(ErrorArea.WEATHER, log.problems.single().first)
    }

    @Test
    fun `GD-16 clear deletes the file`() = runTest {
        val store = FileWeatherCacheStore(file, log)
        store.save(sample)

        store.clear()

        assertFalse(file.exists())
        assertEquals(WeatherCache.EMPTY, store.load())
    }

    @Test
    fun `GD-15 saving into a folder that cannot be written is reported and does not throw`() = runTest {
        val blocked = java.io.File(folder.newFile("not-a-folder"), "cache.json")

        FileWeatherCacheStore(blocked, log).save(sample)

        assertEquals(ErrorArea.WEATHER, log.errors.single().first)
    }
}
