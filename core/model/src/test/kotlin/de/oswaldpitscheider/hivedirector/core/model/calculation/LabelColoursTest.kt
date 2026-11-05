package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabelColoursTest {

    private fun own(colour: LabelColour) = OwnHiveType(testMeta(), colour.name, colour)

    @Test
    fun `QR-37 the predefined types have fixed colours, a hive without a type and a label in advance the honey colour`() {
        assertEquals(
            listOf(LabelColour.BLUE, LabelColour.GREEN, LabelColour.RED, LabelColour.PURPLE, LabelColour.ORANGE, LabelColour.PINK).map { it.rgb },
            HiveType.entries.map { LabelColours.of(it) },
        )
        val warre = own(LabelColour.OLIVE)
        val types = listOf(warre)
        assertEquals(LabelColour.OLIVE.rgb, LabelColours.of(Hive(testMeta(), HiveNumber("V-1"), ownTypeId = warre.meta.id), types))
        assertEquals(LabelColours.HONEY, LabelColours.of(Hive(testMeta(), HiveNumber("V-1")), types))
        assertEquals(LabelColours.HONEY, LabelColours.of(Hive(testMeta(), HiveNumber("V-1"), ownTypeId = testMeta().id), types))
        assertEquals(LabelColour.RED.rgb, LabelColours.of(Hive(testMeta(), HiveNumber("V-1"), type = HiveType.DEUTSCH_NORMALMASS), types))
    }

    @Test
    fun `HT-10 a new own type is offered the first palette colour no predefined and no other own type has`() {
        assertEquals(LabelColour.TEAL, LabelColours.suggest(emptyList()))
        assertEquals(LabelColour.BROWN, LabelColours.suggest(listOf(own(LabelColour.TEAL))))
        assertEquals(LabelColour.BLUE, LabelColours.suggest(listOf(own(LabelColour.TEAL), own(LabelColour.BROWN), own(LabelColour.OLIVE), own(LabelColour.GREY))))
        assertEquals(10, LabelColour.entries.size)
    }
}
