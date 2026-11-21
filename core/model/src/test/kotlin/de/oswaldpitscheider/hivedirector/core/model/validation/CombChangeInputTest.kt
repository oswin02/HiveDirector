package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

// CB-02, CB-03: what a record of combs and boxes needs.
class CombChangeInputTest {

    private val colonyId = UUID(0, 1)
    private val hiveId = UUID(0, 2)
    private val person = UUID(0, 3)
    private val input = CombChangeInput.new(colonyId, TODAY).copy(changes = CombChanges(honeySupers = 1))

    @Test
    fun `CB-02 a new record starts today with every row at 0 and drone brood not cut`() {
        val new = CombChangeInput.new(colonyId, TODAY)

        assertEquals(TODAY, new.date)
        assertEquals(CombChanges.NONE, new.changes)
        assertEquals(false, new.droneBroodCut)
    }

    @Test
    fun `CB-02 CB-03 the rows, drone brood, person and notes are saved with the hive of the placement`() {
        val changes = CombChanges(combs = 30, foundation = 2, broodCombs = -1, foodCombs = -30, droneFrames = 1, honeySupers = 2)

        val record = input.copy(changes = changes, droneBroodCut = true, personId = person, notes = "  Raps  ")
            .toEntity(testMeta(), TODAY, hiveId).valid()

        assertEquals(changes, record.changes)
        assertTrue(record.droneBroodCut)
        assertEquals(person, record.personId)
        assertEquals("Raps", record.notes)
        assertEquals(hiveId, record.hiveId)
        assertEquals(colonyId, record.colonyId)
    }

    @ParameterizedTest
    @ValueSource(ints = [-31, 31])
    fun `CB-02 a row beyond 30 is rejected`(value: Int) {
        input.copy(changes = CombChanges(droneFrames = value)).toEntity(testMeta(), TODAY, hiveId)
            .assertRejectedWithExactly(ValidationError.COMB_CHANGE_OUT_OF_RANGE)
    }

    @Test
    fun `CB-02 every row at 0 without drone brood cut is rejected, drone brood cut alone is enough`() {
        input.copy(changes = CombChanges.NONE).toEntity(testMeta(), TODAY, hiveId)
            .assertRejectedWithExactly(ValidationError.COMB_CHANGE_EMPTY)
        input.copy(changes = CombChanges.NONE, droneBroodCut = true).toEntity(testMeta(), TODAY, hiveId).valid()
    }

    @Test
    fun `CB-02 a date in the future is rejected`() {
        input.copy(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY, hiveId).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
    }
}
