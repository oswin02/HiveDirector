package de.oswaldpitscheider.hivedirector.core.model.weather

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// GD-07: names in the app's language, the three nearest stations of a place with the distance in kilometres.
class WeatherStationsTest {

    private fun station(code: String, lat: Double, lon: Double, de: String = "", it: String = "", en: String = "") =
        WeatherStation(code, de, it, en, lat, lon)

    @Test
    fun `GD-07 the name is in the language of the app, German as fallback for an empty name`() {
        val s = station("A", 46.0, 11.0, de = "Bozen", it = "Bolzano", en = "")
        assertEquals("Bozen", s.name("de"))
        assertEquals("Bolzano", s.name("it"))
        assertEquals("Bozen", s.name("en"))
        assertEquals("Bozen", s.name("fr"))
    }

    @Test
    fun `GD-07 a station without any name is shown by its code`() {
        assertEquals("X1", station("X1", 46.0, 11.0).name("de"))
    }

    @Test
    fun `GD-07 the distance between two points is the great-circle distance in kilometres`() {
        // Bolzano to Merano is about 25 km as the crow flies.
        val km = WeatherStations.distanceKm(46.4983, 11.3548, 46.6713, 11.1594)
        assertEquals(25.0, km, 2.0)
        assertEquals(0.0, WeatherStations.distanceKm(46.0, 11.0, 46.0, 11.0), 1e-9)
    }

    @Test
    fun `GD-07 the three nearest stations come nearest first with the distance rounded`() {
        val stations = listOf(
            station("FAR", 47.0, 12.0),
            station("N1", 46.50, 11.35),
            station("N3", 46.60, 11.35),
            station("N2", 46.55, 11.35),
            station("N4", 46.70, 11.35),
        )
        val near = WeatherStations.nearest(stations, 46.5, 11.35)
        assertEquals(listOf("N1", "N2", "N3"), near.map { it.station.code })
        assertEquals(listOf(0, 6, 11), near.map { it.kilometres })
    }

    @Test
    fun `GD-07 fewer stations than three give what there is`() {
        assertEquals(1, WeatherStations.nearest(listOf(station("A", 46.0, 11.0)), 46.1, 11.1).size)
        assertEquals(0, WeatherStations.nearest(emptyList(), 46.1, 11.1).size)
    }
}

// GD-18: the lines of several years share one axis, by month and day.
class YearSlotsTest {
    @Test
    fun `GD-18 a day has the same slot in every year, a leap day has its own`() {
        assertEquals(0, YearSlots.slotOf(java.time.LocalDate.of(2026, 1, 1)))
        assertEquals(60, YearSlots.slotOf(java.time.LocalDate.of(2026, 3, 1)))
        assertEquals(60, YearSlots.slotOf(java.time.LocalDate.of(2024, 3, 1)))
        assertEquals(59, YearSlots.slotOf(java.time.LocalDate.of(2024, 2, 29)))
        assertEquals(365, YearSlots.slotOf(java.time.LocalDate.of(2025, 12, 31)))
    }

    @Test
    fun `GD-18 a slot gives back the day of a year, none for 29 February in a year without it`() {
        assertEquals(java.time.LocalDate.of(2026, 3, 1), YearSlots.dateOf(2026, 60))
        assertEquals(java.time.LocalDate.of(2024, 2, 29), YearSlots.dateOf(2024, 59))
        assertEquals(null, YearSlots.dateOf(2026, 59))
        assertEquals(null, YearSlots.dateOf(2026, 366))
    }
}
