package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class HiveTypesTest {

    private val box10 = OwnHiveType(testMeta(), "Box 10")
    private val box2 = OwnHiveType(testMeta(), "Box 2")

    private fun hive(type: HiveType? = null, ownTypeId: UUID? = null) = Hive(testMeta(), HiveNumber("V-1"), type = type, ownTypeId = ownTypeId)

    @Test
    fun `HT-03 the choices are the predefined types in their order, then the own types in natural order, then no type`() {
        assertEquals(
            HiveType.entries.map { HiveTypeChoice.Predefined(it) } +
                listOf(HiveTypeChoice.Own(box2.meta.id, "Box 2"), HiveTypeChoice.Own(box10.meta.id, "Box 10"), HiveTypeChoice.None),
            HiveTypes.choices(listOf(box10, box2)),
        )
    }

    @Test
    fun `HT-05 HT-06 HT-07 a hive shows its predefined type, the current name of its own type, deleted type, or none`() {
        val names = mapOf(box2.meta.id to "Box 2 neu")

        assertEquals(HiveTypeLabel.Predefined(HiveType.ZANDER), HiveTypes.label(hive(type = HiveType.ZANDER), names))
        assertEquals(HiveTypeLabel.Own("Box 2 neu"), HiveTypes.label(hive(ownTypeId = box2.meta.id), names))
        assertEquals(HiveTypeLabel.DeletedOwn, HiveTypes.label(hive(ownTypeId = box10.meta.id), names))
        assertNull(HiveTypes.label(hive(), names))
    }

    @Test
    fun `HT-08 a choice matches the hives with that type, no type matches only hives without one`() {
        val zander = hive(type = HiveType.ZANDER)
        val own = hive(ownTypeId = box2.meta.id)
        val none = hive()

        assertEquals(listOf(zander), listOf(zander, own, none).filter { HiveTypes.matches(HiveTypeChoice.Predefined(HiveType.ZANDER), it) })
        assertEquals(listOf(own), listOf(zander, own, none).filter { HiveTypes.matches(HiveTypeChoice.Own(box2.meta.id, "Box 2"), it) })
        assertEquals(listOf(none), listOf(zander, own, none).filter { HiveTypes.matches(HiveTypeChoice.None, it) })
        assertEquals(HiveTypeChoice.Own(box2.meta.id, "Box 2"), HiveTypes.choiceOf(own, HiveTypes.choices(listOf(box2))))
        assertEquals(HiveTypeChoice.None, HiveTypes.choiceOf(none, HiveTypes.choices(listOf(box2))))
    }

    @Test
    fun `HT-12 honey can be removed from every predefined type except the nucleus box and the mating nuc`() {
        assertEquals(
            listOf(true, true, true, true, false, false),
            HiveType.entries.map { HiveTypes.removalAllowed(it, null) },
        )
    }

    @Test
    fun `HT-11 the setting of a predefined type decides about removal, weight, name and colour`() {
        val setting = HiveTypeSetting(testMeta(), HiveType.NUCLEUS_BOX, "Kleinst", LabelColour.GREY, true, Grams(1_800))

        assertTrue(HiveTypes.removalAllowed(HiveType.NUCLEUS_BOX, setting))
        assertEquals(Grams(1_800), HiveTypes.combWeight(HiveType.NUCLEUS_BOX, setting))
        assertNull(HiveTypes.combWeight(HiveType.NUCLEUS_BOX, null))
        assertEquals("Kleinst", HiveTypes.name(HiveType.NUCLEUS_BOX, setting))
        assertNull(HiveTypes.name(HiveType.NUCLEUS_BOX, null))
        assertEquals(LabelColour.GREY.rgb, LabelColours.of(HiveType.NUCLEUS_BOX, setting))
        assertEquals(LabelColour.ORANGE.rgb, LabelColours.of(HiveType.NUCLEUS_BOX, null))
    }

    @Test
    fun `HT-11 a hive takes the label colour of the setting of its predefined type`() {
        val setting = HiveTypeSetting(testMeta(), HiveType.DADANT, colour = LabelColour.OLIVE)
        val hive = hive(HiveType.DADANT)

        assertEquals(LabelColour.OLIVE.rgb, LabelColours.of(hive, emptyList(), listOf(setting)))
        assertEquals(LabelColour.BLUE.rgb, LabelColours.of(hive, emptyList()))
    }

    @Test
    fun `HT-11 a changed name of a predefined type shows in the choices and on the hive`() {
        val setting = HiveTypeSetting(testMeta(), HiveType.DADANT, name = "Dadant 12")

        val choices = HiveTypes.choices(emptyList(), listOf(setting))

        assertEquals(HiveTypeChoice.Predefined(HiveType.DADANT, "Dadant 12"), choices.first())
        assertEquals(HiveTypeChoice.Predefined(HiveType.ZANDER), choices[1])
        assertEquals(HiveTypeLabel.Predefined(HiveType.DADANT, "Dadant 12"), HiveTypes.label(hive(HiveType.DADANT), emptyMap(), listOf(setting)))
        assertEquals(HiveTypeLabel.Predefined(HiveType.DADANT), HiveTypes.label(hive(HiveType.DADANT), emptyMap()))
    }
}
