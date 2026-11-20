package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.BROOD_FRAMES_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.FOOD_STORES_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.STRENGTH_OUT_OF_RANGE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class InspectionInputTest {

    private val colonyId = UUID(0, 1)
    private val input = InspectionInput.new(colonyId, TODAY)

    @Test
    fun `IN-02 a new inspection starts with today's date`() {
        assertEquals(TODAY, InspectionInput.new(colonyId, TODAY).date)
        assertEquals(colonyId, InspectionInput.new(colonyId, TODAY).colonyId)
    }

    @Test
    fun `IN-02 today and earlier dates are accepted`() {
        input.toEntity(testMeta(), TODAY, hiveId = null).valid()
        input.copy(date = TODAY.minusDays(3)).toEntity(testMeta(), TODAY, hiveId = null).valid()
    }

    @Test
    fun `IN-02 a date in the future is rejected`() {
        input.copy(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY, hiveId = null).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 3, 5])
    fun `IN-03 strength and food stores accept 1 to 5`(value: Int) {
        val inspection = input.copy(strength = value, foodStores = value).toEntity(testMeta(), TODAY, hiveId = null).valid()

        assertEquals(Scale1to5(value), inspection.strength)
        assertEquals(Scale1to5(value), inspection.foodStores)
    }

    @Test
    fun `IN-03 empty strength and food stores mean not assessed`() {
        val inspection = input.toEntity(testMeta(), TODAY, hiveId = null).valid()

        assertNull(inspection.strength)
        assertNull(inspection.foodStores)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 6])
    fun `IN-03 strength outside 1 to 5 is rejected`(value: Int) {
        input.copy(strength = value).toEntity(testMeta(), TODAY, hiveId = null).assertRejectedWithExactly(STRENGTH_OUT_OF_RANGE)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 6])
    fun `IN-03 food stores outside 1 to 5 are rejected`(value: Int) {
        input.copy(foodStores = value).toEntity(testMeta(), TODAY, hiveId = null).assertRejectedWithExactly(FOOD_STORES_OUT_OF_RANGE)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 12, 30])
    fun `IN-04 brood frames accept 0 to 30`(frames: Int) {
        assertEquals(frames, input.copy(broodFrames = frames).toEntity(testMeta(), TODAY, hiveId = null).valid().broodFrames)
    }

    @Test
    fun `IN-04 empty brood frames are accepted`() {
        assertNull(input.toEntity(testMeta(), TODAY, hiveId = null).valid().broodFrames)
    }

    @ParameterizedTest
    @ValueSource(ints = [-1, 31])
    fun `IN-04 brood frames outside 0 to 30 are rejected`(frames: Int) {
        input.copy(broodFrames = frames).toEntity(testMeta(), TODAY, hiveId = null).assertRejectedWithExactly(BROOD_FRAMES_OUT_OF_RANGE)
    }

    @Test
    fun `IN-05 every queen cells value or empty is accepted`() {
        (QueenCells.entries + null).forEach { cells ->
            assertEquals(cells, input.copy(queenCells = cells).toEntity(testMeta(), TODAY, hiveId = null).valid().queenCells)
        }
    }

    @Test
    fun `IN-07 notes are trimmed and empty notes become null`() {
        assertEquals("calm", input.copy(notes = "  calm ").toEntity(testMeta(), TODAY, hiveId = null).valid().notes)
        assertNull(input.copy(notes = "   ").toEntity(testMeta(), TODAY, hiveId = null).valid().notes)
    }

    @Test
    fun `WA-02 an inspection keeps the person who did it`() {
        val person = java.util.UUID(0, 2)
        assertEquals(person, input.copy(personId = person).toEntity(testMeta(), TODAY, hiveId = null).valid().personId)
        assertNull(input.toEntity(testMeta(), TODAY, hiveId = null).valid().personId)
    }

    @ParameterizedTest
    @ValueSource(ints = [2, 3, 5, 8])
    fun `BT-01 the traits accept 1 to 4 in steps of 0,5, stored as half points`(halves: Int) {
        val inspection = input.copy(gentleness = halves, calmness = halves, swarmTendency = halves).toEntity(testMeta(), TODAY, hiveId = null).valid()

        assertEquals(halves / 2.0, inspection.gentleness?.points)
        assertEquals(halves, inspection.swarmTendency?.halves)
    }

    @ParameterizedTest
    @ValueSource(ints = [-1, 0, 1, 9, 10])
    fun `BT-01 a trait outside 1 to 4 is rejected`(halves: Int) {
        input.copy(calmness = halves).toEntity(testMeta(), TODAY, hiveId = null).assertRejectedWithExactly(ValidationError.TRAIT_OUT_OF_RANGE)
    }

    @Test
    fun `BT-01 empty traits mean not assessed`() {
        val inspection = input.toEntity(testMeta(), TODAY, hiveId = null).valid()

        assertNull(inspection.gentleness)
        assertNull(inspection.calmness)
        assertNull(inspection.swarmTendency)
    }

    @Test
    fun `IN-14 combs given and taken from -30 to +30 are saved per kind`() {
        val changes = CombChanges(combs = 30, foundation = 2, broodCombs = -1, foodCombs = -30)

        val inspection = input.copy(combChanges = changes).toEntity(testMeta(), TODAY, hiveId = null).valid()

        assertEquals(changes, inspection.combChanges)
    }

    @ParameterizedTest
    @ValueSource(ints = [-31, 31])
    fun `IN-14 combs given or taken beyond 30 are rejected`(value: Int) {
        input.copy(combChanges = CombChanges(foodCombs = value)).toEntity(testMeta(), TODAY, hiveId = null)
            .assertRejectedWithExactly(ValidationError.COMB_CHANGE_OUT_OF_RANGE)
    }
}
