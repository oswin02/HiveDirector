package de.oswaldpitscheider.hivedirector.feature.hives

import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.testing.ReferenceData
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.fastestMillis
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.ApiaryOverviewItems
import de.oswaldpitscheider.hivedirector.feature.hives.colony.ColonyListItems
import de.oswaldpitscheider.hivedirector.feature.hives.hive.HiveListItems
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** LO-01 with the reference data of a large operation: 100 apiaries, 1500 hives, 1000 colonies, two years of records. */
class LargeOperationsScaleTest {
    private val data = ReferenceData()

    @Test
    fun `LO-01 the colony list builds in less than 300 ms with the reference data`() {
        val millis = fastestMillis {
            ColonyListItems.build(data.colonies, data.placements, data.hives, data.apiaries, data.inspections, data.treatments, SeasonIntervals.DEFAULT, TODAY, data.queens, data.queenAssignments)
        }

        assertTrue(millis < 300, "$millis ms")
    }

    @Test
    fun `LO-01 the hive list builds in less than 300 ms with the reference data`() {
        val open = data.placements.filter { it.to == null }

        val millis = fastestMillis { HiveListItems.build(data.hives, data.colonies, open) }

        assertTrue(millis < 300, "$millis ms")
    }

    @Test
    fun `LO-01 the apiary overview builds in less than 300 ms with the reference data`() {
        val millis = fastestMillis {
            ApiaryOverviewItems.build(data.apiaries, data.hives, data.colonies, data.placements, data.inspections, data.treatments, SeasonIntervals.DEFAULT, TODAY)
        }

        assertTrue(millis < 300, "$millis ms")
    }
}
