package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class RearingSeriesTest {

    @Test
    fun `RS-05 the table of steps with their days, colonies and on states, DRONES and the station steps off`() {
        assertEquals(
            listOf(
                RearingStepPlan(RearingStep.DRONES, -25, false),
                RearingStepPlan(RearingStep.FINISHER_PREPARE, -9, true),
                RearingStepPlan(RearingStep.STARTER_PREPARE, -1, true),
                RearingStepPlan(RearingStep.GRAFT, 0, true),
                RearingStepPlan(RearingStep.ACCEPTANCE, 1, true),
                RearingStepPlan(RearingStep.CAPPING, 5, true),
                RearingStepPlan(RearingStep.CELLS_OUT, 10, true),
                RearingStepPlan(RearingStep.EMERGENCE, 12, true),
                RearingStepPlan(RearingStep.TO_STATION, 15, false),
                RearingStepPlan(RearingStep.FROM_STATION, 14, false),
                RearingStepPlan(RearingStep.LAYING, 28, true),
            ),
            RearingStep.table(),
        )
        assertEquals(
            listOf(StepColony.FINISHER, StepColony.STARTER, StepColony.STARTER, StepColony.STARTER, StepColony.FINISHER, StepColony.FINISHER),
            RearingStep.entries.mapNotNull { it.colony },
        )
    }

    @Test
    fun `RS-05 a new series keeps the table, and a step it does not know has no plan`() {
        val meta = RecordMeta(UUID(0, 1), 1, java.time.Instant.EPOCH, UUID(0, 2), null)
        val series = RearingSeries(meta, "2027-1", LocalDate.of(2027, 5, 20), steps = RearingStep.table().drop(1))

        assertEquals(RearingStepPlan(RearingStep.GRAFT, 0, true), series.plan(RearingStep.GRAFT))
        assertNull(series.plan(RearingStep.DRONES))
        assertEquals(RearingStep.table(), RearingSeries(meta, "2027-2", LocalDate.of(2027, 6, 1)).steps)
    }
}
