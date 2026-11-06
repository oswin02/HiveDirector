package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class HoneyRemovalsTest {

    private val colony = UUID.randomUUID()
    private val warre = OwnHiveType(testMeta(), "Warré", removalAllowed = false, combWeight = Grams(1_800))

    private fun hive(type: HiveType? = null, own: UUID? = null) = Hive(testMeta(), HiveNumber("V-1"), type = type, ownTypeId = own)

    private fun placed(hive: Hive) = listOf(ColonyPlacement(testMeta(), colony, hive.meta.id, LocalDate.of(2026, 5, 1), null))

    @Test
    fun `HV-18 honey can be removed from a colony without a hive, and from one in a hive without a type`() {
        assertTrue(HoneyRemovals.allowed(colony, emptyList(), emptyList(), emptyList(), emptyList()))
        val plain = hive()
        assertTrue(HoneyRemovals.allowed(colony, placed(plain), listOf(plain), emptyList(), emptyList()))
    }

    @Test
    fun `HV-18 HT-12 a nucleus box and a mating nuc allow no removal unless their setting says so`() {
        val nuc = hive(HiveType.NUCLEUS_BOX)
        val onSwitch = HiveTypeSetting(testMeta(), HiveType.NUCLEUS_BOX, removalAllowed = true)

        assertFalse(HoneyRemovals.allowed(colony, placed(nuc), listOf(nuc), emptyList(), emptyList()))
        assertTrue(HoneyRemovals.allowed(colony, placed(nuc), listOf(nuc), emptyList(), listOf(onSwitch)))
    }

    @Test
    fun `HV-18 an own type decides by its own switch`() {
        val own = hive(own = warre.meta.id)

        assertFalse(HoneyRemovals.allowed(colony, placed(own), listOf(own), listOf(warre), emptyList()))
    }

    @Test
    fun `HV-17 the estimate shown while typing is the combs times the weight, only for valid combs`() {
        val weight = Grams(2_250)

        assertEquals(Grams(13_500), HoneyRemovals.estimate("6", weight))
        assertEquals(Grams(13_500), HoneyRemovals.estimate(" 6 ", weight))
        assertNull(HoneyRemovals.estimate("6", null))
        assertNull(HoneyRemovals.estimate("", weight))
        assertNull(HoneyRemovals.estimate("0", weight))
        assertNull(HoneyRemovals.estimate("100", weight))
        assertNull(HoneyRemovals.estimate("viele", weight))
    }

    @Test
    fun `HV-17 the weight of a full honey comb comes from the setting of the hive type`() {
        val dadant = hive(HiveType.DADANT)
        val own = hive(own = warre.meta.id)
        val setting = HiveTypeSetting(testMeta(), HiveType.DADANT, combWeight = Grams(2_250))

        assertEquals(Grams(2_250), HoneyRemovals.combWeight(colony, placed(dadant), listOf(dadant), emptyList(), listOf(setting)))
        assertNull(HoneyRemovals.combWeight(colony, placed(dadant), listOf(dadant), emptyList(), emptyList()))
        assertEquals(Grams(1_800), HoneyRemovals.combWeight(colony, placed(own), listOf(own), listOf(warre), emptyList()))
        assertNull(HoneyRemovals.combWeight(colony, emptyList(), emptyList(), emptyList(), emptyList()))
    }
}
