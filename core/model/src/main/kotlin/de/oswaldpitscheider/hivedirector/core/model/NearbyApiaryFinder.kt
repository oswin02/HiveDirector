package de.oswaldpitscheider.hivedirector.core.model

import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStations
import kotlinx.coroutines.flow.first
import java.util.UUID

/** What looking for the apiary at the phone's position led to (AL-15, AL-16). */
sealed interface NearbyResult {
    data class Found(val apiaryId: UUID, val name: String) : NearbyResult

    /** No apiary with coordinates lies within [NearbyApiaryFinder.RADIUS_METRES] (AL-16). */
    data object NoneNearby : NearbyResult

    data object NoPermission : NearbyResult

    data object LocationOff : NearbyResult

    data object TimedOut : NearbyResult
}

/** AL-15: takes the phone's position once and finds the nearest apiary within [RADIUS_METRES]. Keeps nothing (ADR 0103). */
class NearbyApiaryFinder(private val apiaries: ApiaryRepository, private val position: PositionProvider) {
    suspend fun find(): NearbyResult = when (val result = position.current()) {
        PositionResult.NoPermission -> NearbyResult.NoPermission
        PositionResult.LocationOff -> NearbyResult.LocationOff
        PositionResult.TimedOut -> NearbyResult.TimedOut
        is PositionResult.Found -> apiaries.observeAll().first()
            .mapNotNull { apiary ->
                val lat = apiary.latitude ?: return@mapNotNull null
                val lon = apiary.longitude ?: return@mapNotNull null
                apiary to WeatherStations.distanceKm(result.latitude, result.longitude, lat, lon) * 1000
            }
            .filter { it.second <= RADIUS_METRES }
            .minByOrNull { it.second }
            ?.let { NearbyResult.Found(it.first.meta.id, it.first.name) }
            ?: NearbyResult.NoneNearby
    }

    companion object {
        const val RADIUS_METRES = 500
    }
}
