package de.oswaldpitscheider.hivedirector.core.model.weather

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

// ADR 0101, GD-15: the file holds numbers per day, not measurements.
class WeatherCacheCodecTest {

    @Test
    fun `GD-15 the cache is written and read again as it was`() {
        val cache = WeatherCache(
            stations = listOf(WeatherStation("A1", "Graun", "Curon", "Graun", 46.8, 10.5)),
            stationsFetchedAt = Instant.parse("2026-04-12T08:00:00Z"),
            years = mapOf(
                "A1" to mapOf(
                    2026 to StationYear(
                        mapOf(LocalDate.parse("2026-01-01") to -2.5, LocalDate.parse("2026-01-02") to 3.25),
                        LocalDate.parse("2026-01-03"),
                        Instant.parse("2026-04-12T08:00:00Z"),
                    ),
                    2025 to StationYear(),
                ),
            ),
        )

        assertEquals(cache, WeatherCacheCodec.decode(WeatherCacheCodec.encode(cache)))
        assertEquals(WeatherCache.EMPTY, WeatherCacheCodec.decode(WeatherCacheCodec.encode(WeatherCache.EMPTY)))
    }

    @Test
    fun `GD-15 a text that is not a cache gives none`() {
        assertNull(WeatherCacheCodec.decode("not json"))
        assertNull(WeatherCacheCodec.decode("""{"years": 5}"""))
        assertNull(WeatherCacheCodec.decode(""))
    }
}
