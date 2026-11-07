package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LabelSizesTest {

    private val nuc = LabelSize(45, 50)

    @Test
    fun `HT-13 a hive takes the label size of its predefined type's setting`() {
        val hive = Hive(testMeta(), HiveNumber("BK-1"), type = HiveType.MATING_NUC)
        val setting = HiveTypeSetting(testMeta(), HiveType.MATING_NUC, labelSize = nuc)

        assertEquals(nuc, LabelSizes.of(hive, emptyList(), listOf(setting)))
    }

    @Test
    fun `HT-13 a hive takes the label size of its own type`() {
        val own = OwnHiveType(testMeta(), "Warré", labelSize = nuc)
        val hive = Hive(testMeta(), HiveNumber("WA-1"), ownTypeId = own.meta.id)

        assertEquals(nuc, LabelSizes.of(hive, listOf(own), emptyList()))
    }

    @Test
    fun `HT-13 a hive without a type, or whose type has no size, has none`() {
        assertNull(LabelSizes.of(Hive(testMeta(), HiveNumber("V-1")), emptyList(), emptyList()))
        assertNull(LabelSizes.of(Hive(testMeta(), HiveNumber("DA-1"), type = HiveType.DADANT), emptyList(), emptyList()))
    }

    @Test
    fun `HV-29 a container takes the label size of its type, none without a type or after its type was deleted`() {
        val bucket = ContainerType(testMeta(), "Eimer", "EI-", nuc)

        assertEquals(nuc, LabelSizes.of(HarvestContainer(testMeta(), "Eimer 1", typeId = bucket.meta.id), listOf(bucket)))
        assertNull(LabelSizes.of(HarvestContainer(testMeta(), "Eimer 2"), listOf(bucket)))
        assertNull(LabelSizes.of(HarvestContainer(testMeta(), "Eimer 3", typeId = java.util.UUID.randomUUID()), listOf(bucket)))
    }

    @Test
    fun `HT-13 QR-11 a size replaces the label size of the page, margin and gap stay`() {
        val page = LabelPage(60, 65, marginMm = 8, gapMm = 2)

        assertEquals(LabelPage(45, 50, marginMm = 8, gapMm = 2), LabelSizes.page(page, nuc))
        assertEquals(page, LabelSizes.page(page, null))
    }
}
