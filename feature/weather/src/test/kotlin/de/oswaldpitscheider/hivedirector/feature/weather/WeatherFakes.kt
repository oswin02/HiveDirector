package de.oswaldpitscheider.hivedirector.feature.weather

import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import java.time.Instant

class MutableClock(var now: Instant) : Clock {
    override fun now(): Instant = now
}

fun station(code: String, de: String, lat: Double = 46.5, lon: Double = 11.35, it: String = de, en: String = de) =
    WeatherStation(code, de, it, en, lat, lon)
