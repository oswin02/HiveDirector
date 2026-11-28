package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiarySummary
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import java.util.UUID

/** One apiary on the map (AM-05, AM-06). */
data class ApiaryMarker(
    val id: UUID,
    val name: String,
    override val position: GeoPoint,
    val activeColonies: Int,
    val overdueInspections: Int,
    val openTasks: Int,
) : MapMarker {
    /** AM-05: something needs doing here. */
    override val flagged: Boolean get() = overdueInspections + openTasks > 0
}

/** AM-04: the markers of the apiaries with a position, and those without one. */
data class MapContent(val markers: List<ApiaryMarker>, val unplaced: List<Apiary>)

/** The position of an apiary, null unless both coordinates are set. */
val Apiary.position: GeoPoint?
    get() {
        val latitude = latitude ?: return null
        val longitude = longitude ?: return null
        return GeoPoint(latitude, longitude)
    }

object MapMarkers {
    fun of(summaries: List<ApiarySummary>): MapContent {
        val markers = summaries.mapNotNull { summary ->
            val position = summary.apiary.position ?: return@mapNotNull null
            ApiaryMarker(summary.apiary.meta.id, summary.apiary.name, position, summary.activeColonies, summary.overdueInspections, summary.openTasks)
        }
        val placed = markers.mapTo(mutableSetOf()) { it.id }
        return MapContent(
            markers = markers.sortedWith(compareBy(NaturalOrder) { it.name }),
            unplaced = summaries.map { it.apiary }.filter { it.meta.id !in placed }.sortedWith(compareBy(NaturalOrder) { it.name }),
        )
    }
}
