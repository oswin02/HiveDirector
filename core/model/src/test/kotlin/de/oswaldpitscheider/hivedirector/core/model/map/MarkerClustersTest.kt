package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MarkerClustersTest {
    private fun marker(name: String, latitude: Double, longitude: Double, overdue: Int = 0) =
        ApiaryMarker(UUID.randomUUID(), name, GeoPoint(latitude, longitude), activeColonies = 1, overdueInspections = overdue, openTasks = 0)

    private val near = listOf(marker("a", 46.7000, 11.6000), marker("b", 46.7010, 11.6010, overdue = 1))
    private val far = marker("c", 46.2000, 11.0000)

    @Test
    fun `AM-05 markers close together merge into one that shows their number`() {
        val groups = MarkerClusters.cluster(near + far, zoom = 9.0)

        val cluster = groups.filterIsInstance<MarkerGroup.Cluster<ApiaryMarker>>().single()
        assertEquals(2, cluster.markers.size)
        assertTrue(cluster.flagged)
        assertEquals(46.7005, cluster.center.latitude, 1e-6)
        assertEquals(1, groups.filterIsInstance<MarkerGroup.Single<ApiaryMarker>>().size)
    }

    @Test
    fun `AM-05 a cluster opens when zoomed to its expansion zoom`() {
        val cluster = MarkerClusters.cluster(near, zoom = 9.0).single() as MarkerGroup.Cluster

        assertTrue(cluster.expansionZoom > 9.0)
        assertEquals(2, MarkerClusters.cluster(near, cluster.expansionZoom).size)
    }

    @Test
    fun `AM-05 markers at the very same spot stay one cluster up to the highest zoom`() {
        val same = listOf(marker("a", 46.7, 11.6), marker("b", 46.7, 11.6))

        val cluster = MarkerClusters.cluster(same, zoom = 12.0).single() as MarkerGroup.Cluster

        assertEquals(MarkerClusters.MAX_ZOOM, cluster.expansionZoom)
    }
}
