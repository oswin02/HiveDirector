package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiarySummary
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MapMarkersTest {
    private fun summary(name: String, latitude: Double?, longitude: Double?, overdue: Int = 0, tasks: Int = 0) =
        ApiarySummary(Apiary(testMeta(), name, latitude = latitude, longitude = longitude), activeColonies = 3, overdueInspections = overdue, runningWithdrawals = 0, openTasks = tasks)

    @Test
    fun `AM-04 apiaries with coordinates get a marker, the others are listed by name`() {
        val content = MapMarkers.of(listOf(summary("B", null, null), summary("Alm", 46.7, 11.6), summary("A", 46.1, null)))

        assertEquals(listOf("Alm"), content.markers.map { it.name })
        assertEquals(GeoPoint(46.7, 11.6), content.markers.single().position)
        assertEquals(listOf("A", "B"), content.unplaced.map { it.name })
    }

    @Test
    fun `AM-05 a marker is flagged by an overdue inspection or an open task`() {
        val markers = MapMarkers.of(listOf(summary("a", 1.0, 1.0, overdue = 1), summary("b", 1.0, 1.0, tasks = 1), summary("c", 1.0, 1.0))).markers.associateBy { it.name }

        assertTrue(markers.getValue("a").flagged)
        assertTrue(markers.getValue("b").flagged)
        assertFalse(markers.getValue("c").flagged)
    }
}
