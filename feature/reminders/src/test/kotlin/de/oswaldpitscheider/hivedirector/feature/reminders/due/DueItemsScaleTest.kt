package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.model.calculation.DueItems
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.testing.ReferenceData
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.fastestMillis
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** LO-01 with the reference data of a large operation. */
class DueItemsScaleTest {
    private val data = ReferenceData()

    @Test
    fun `LO-01 the due items build in less than 300 ms with the reference data`() {
        val millis = fastestMillis {
            DueItems.list(data.colonies, data.placements, data.inspections, data.treatments, data.reminders, SeasonIntervals.DEFAULT, TODAY)
        }

        assertTrue(millis < 300, "$millis ms")
    }
}
