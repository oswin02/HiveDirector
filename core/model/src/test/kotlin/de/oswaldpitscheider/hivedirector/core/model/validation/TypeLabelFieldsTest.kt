package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The label size and the prefix of hive types and container types (HT-13, HT-14, HV-28). */
class TypeLabelFieldsTest {

    private val meta = testMeta()

    private fun setting(width: String? = null, height: String? = null, prefix: String? = null, page: LabelPage = LabelPage.DEFAULT) =
        HiveTypeSettingInput(HiveType.DADANT, prefix = prefix, labelWidthMm = width, labelHeightMm = height, labelPage = page).toEntity(meta)

    @Test
    fun `HT-13 a size is both sides or none`() {
        assertEquals(LabelSize(45, 50), (setting("45", "50") as Validated.Valid).value.labelSize)
        assertEquals(null, (setting() as Validated.Valid).value.labelSize)
        assertEquals(Validated.Invalid(setOf(ValidationError.LABEL_SIZE_INCOMPLETE)), setting(width = "45"))
    }

    @Test
    fun `HT-13 QR-40 sides are 40 to 200 mm, whole numbers`() {
        assertEquals(Validated.Invalid(setOf(ValidationError.LABEL_WIDTH_OUT_OF_RANGE)), setting("39", "50"))
        assertEquals(Validated.Invalid(setOf(ValidationError.LABEL_HEIGHT_OUT_OF_RANGE)), setting("50", "201"))
        assertEquals(Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT)), setting("4,5", "50"))
    }

    @Test
    fun `HT-13 QR-14 a size with which no label fits on A4 with the margin of the settings is rejected`() {
        assertEquals(Validated.Invalid(setOf(ValidationError.LABELS_DO_NOT_FIT)), setting("200", "60", page = LabelPage(60, 65, marginMm = 10, gapMm = 0)))
        assertEquals(LabelSize(190, 60), (setting("190", "60", page = LabelPage(60, 65, marginMm = 10, gapMm = 0)) as Validated.Valid).value.labelSize)
    }

    @Test
    fun `HT-14 a prefix is trimmed, 1 to 10 characters, without a pipe, and empty keeps the default`() {
        assertEquals("D-", (setting(prefix = " D- ") as Validated.Valid).value.prefix)
        assertEquals(null, (setting(prefix = "  ") as Validated.Valid).value.prefix)
        assertEquals(Validated.Invalid(setOf(ValidationError.PREFIX_TOO_LONG)), setting(prefix = "ABCDEFGHIJK"))
        assertEquals(Validated.Invalid(setOf(ValidationError.PREFIX_INVALID)), setting(prefix = "A|B"))
    }

    @Test
    fun `HT-14 an own type without a prefix gets the suggestion from its name`() {
        val own = (OwnHiveTypeInput(name = "Warré").toEntity(meta) as Validated.Valid).value

        assertEquals("WA-", own.prefix)
        assertEquals("W-", (OwnHiveTypeInput(name = "Warré", prefix = "W-").toEntity(meta) as Validated.Valid).value.prefix)
    }

    @Test
    fun `HV-28 a container type has a name, a prefix offered from the name and an optional size`() {
        val bucket = (ContainerTypeInput(name = "Eimer 25 kg", labelWidthMm = "50", labelHeightMm = "50").toEntity(meta) as Validated.Valid).value

        assertEquals(ContainerType(meta, "Eimer 25 kg", "EI-", LabelSize(50, 50)), bucket)
        assertEquals(Validated.Invalid(setOf(ValidationError.NAME_MISSING)), ContainerTypeInput(name = " ").toEntity(meta))
        assertEquals(Validated.Invalid(setOf(ValidationError.NAME_TOO_LONG)), ContainerTypeInput(name = "x".repeat(21)).toEntity(meta))
    }
}
