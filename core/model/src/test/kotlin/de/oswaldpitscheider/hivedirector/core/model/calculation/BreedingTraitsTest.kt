package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// BT-04, BT-05: the traits of a colony in a year.
class BreedingTraitsTest {

    private val colony = UUID.randomUUID()

    private fun inspection(
        date: String,
        gentleness: Double? = null,
        calmness: Double? = null,
        swarm: Double? = null,
        cells: QueenCells? = null,
        colonyId: UUID = colony,
    ) = Inspection(
        testMeta(), colonyId, null, LocalDate.parse(date), queenCells = cells,
        gentleness = gentleness?.let { TraitScore((it * 2).toInt()) }, calmness = calmness?.let { TraitScore((it * 2).toInt()) },
        swarmTendency = swarm?.let { TraitScore((it * 2).toInt()) },
    )

    @Test
    fun `BT-04 the year shows the average of gentleness and of calmness and the number of recordings`() {
        val list = listOf(
            inspection("2026-05-01", gentleness = 4.0, calmness = 3.5),
            inspection("2026-06-01", gentleness = 3.0, calmness = 3.0),
            inspection("2026-07-01", gentleness = 3.5),
            inspection("2025-07-01", gentleness = 1.0, calmness = 1.0),
            inspection("2026-07-02", gentleness = 1.0, colonyId = UUID.randomUUID()),
            inspection("2026-08-01"),
        )

        val season = BreedingTraits.season(colony, 2026, list)!!

        assertEquals(3.5, season.gentleness)
        assertEquals(3.3, season.calmness)
        assertEquals(3, season.recordings)
    }

    @Test
    fun `BT-04 below 4 recordings the app says the guide asks for 4 to 5`() {
        val three = (1..3).map { inspection("2026-0${it + 4}-01", gentleness = 4.0) }
        val four = (1..4).map { inspection("2026-0${it + 4}-01", calmness = 4.0) }

        assertTrue(BreedingTraits.season(colony, 2026, three)!!.belowGuide)
        assertFalse(BreedingTraits.season(colony, 2026, four)!!.belowGuide)
    }

    @Test
    fun `BT-05 the swarming tendency of the year is the lowest recorded value`() {
        val list = listOf(
            inspection("2026-05-01", swarm = 4.0),
            inspection("2026-06-01", swarm = 2.5),
            inspection("2026-07-01", swarm = 3.0),
        )

        assertEquals(TraitScore(5), BreedingTraits.season(colony, 2026, list)!!.swarmTendency)
    }

    @Test
    fun `BT-05 emergency and supersedure queen cells do not lower the swarming tendency`() {
        val list = listOf(
            inspection("2026-05-01", swarm = 4.0, cells = QueenCells.NONE),
            inspection("2026-06-01", swarm = 1.0, cells = QueenCells.EMERGENCY),
            inspection("2026-07-01", swarm = 1.5, cells = QueenCells.SUPERSEDURE),
            inspection("2026-08-01", swarm = 3.5, cells = QueenCells.SWARM),
        )

        assertEquals(TraitScore(7), BreedingTraits.season(colony, 2026, list)!!.swarmTendency)
    }

    @Test
    fun `a year without any trait has no summary, and the latest year with one is shown`() {
        val list = listOf(inspection("2025-06-01", gentleness = 3.0), inspection("2026-06-01"))

        assertNull(BreedingTraits.season(colony, 2026, list))
        assertEquals(2025, BreedingTraits.latest(colony, LocalDate.of(2026, 11, 18), list)?.year)
        assertEquals(2026, BreedingTraits.latest(colony, LocalDate.of(2026, 11, 18), list + inspection("2026-07-01", calmness = 3.0))?.year)
        assertNull(BreedingTraits.latest(UUID.randomUUID(), LocalDate.of(2026, 11, 18), list))
    }
}
