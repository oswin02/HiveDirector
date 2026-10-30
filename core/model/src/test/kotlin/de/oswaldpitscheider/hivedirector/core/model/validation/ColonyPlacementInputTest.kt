package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.END_BEFORE_START
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class ColonyPlacementInputTest {

    private val input = ColonyPlacementInput(colonyId = UUID(0, 1), hiveId = UUID(0, 2), from = TODAY)

    @Test
    fun `HM-36 start date today or earlier is accepted`() {
        input.toEntity(testMeta(), TODAY).valid()
        input.copy(from = TODAY.minusYears(1)).toEntity(testMeta(), TODAY).valid()
    }

    @Test
    fun `HM-36 start date in the future is rejected`() {
        input.copy(from = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @Test
    fun `HM-36 end date before start date is rejected`() {
        input.copy(from = TODAY, to = TODAY.minusDays(1)).toEntity(testMeta(), TODAY)
            .assertRejectedWithExactly(END_BEFORE_START)
    }

    @Test
    fun `HM-36 end date on the start date is accepted`() {
        val placement = input.copy(to = TODAY).toEntity(testMeta(), TODAY).valid()

        assertEquals(TODAY, placement.to)
    }
}
