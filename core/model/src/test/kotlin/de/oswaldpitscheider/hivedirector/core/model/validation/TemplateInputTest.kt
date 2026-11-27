package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DUE_IN_DAYS_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.INSPECTION_TEMPLATE_EMPTY
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.LENGTH_DAYS_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.PRODUCT_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.STRENGTH_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TITLE_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.WITHDRAWAL_DAYS_NEGATIVE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class TemplateInputTest {

    private val oxalic = TreatmentTemplateInput(product = "Oxalic acid")

    private fun treatment(input: TreatmentTemplateInput = oxalic, name: String? = "Trickle") =
        TemplateInput(name = name, content = input).toEntity(testMeta(), position = 0)

    @Test
    fun `TP-01 a template has a trimmed name of 1 to 40 characters, a kind, its position and the quick action mark`() {
        val template = TemplateInput(name = " Trickle ", quickAction = true, content = oxalic).toEntity(testMeta(), position = 3).valid()

        assertEquals("Trickle", template.name)
        assertEquals(TemplateKind.TREATMENT, template.kind)
        assertEquals(3, template.position)
        assertTrue(template.quickAction)
        treatment(name = "x".repeat(40)).valid()
        treatment(name = " ").assertRejectedWithExactly(NAME_MISSING)
        treatment(name = "x".repeat(41)).assertRejectedWithExactly(NAME_TOO_LONG)
    }

    @Test
    fun `TP-02 a treatment template needs a product, takes 1 to 60 days and withdrawal days of 0 or more`() {
        val full = treatment(TreatmentTemplateInput(" Oxalic acid ", dose = " 50 ml ", lengthDays = 7, withdrawalDays = 0, notes = " trickled ")).valid()

        assertEquals(TemplateContent.Treatment("Oxalic acid", "50 ml", 7, 0, "trickled"), full.content)
        treatment(TreatmentTemplateInput(lengthDays = 60, product = "x")).valid()
        treatment(TreatmentTemplateInput(product = " ")).assertRejectedWithExactly(PRODUCT_MISSING)
        treatment(TreatmentTemplateInput(product = "x", lengthDays = 0)).assertRejectedWithExactly(LENGTH_DAYS_OUT_OF_RANGE)
        treatment(TreatmentTemplateInput(product = "x", lengthDays = 61)).assertRejectedWithExactly(LENGTH_DAYS_OUT_OF_RANGE)
        treatment(TreatmentTemplateInput(product = "x", withdrawalDays = -1)).assertRejectedWithExactly(WITHDRAWAL_DAYS_NEGATIVE)
    }

    @Test
    fun `TP-02 the withdrawal days of a treatment template may stay empty, and a new form starts empty`() {
        assertNull((treatment().valid().content as TemplateContent.Treatment).withdrawalDays)
        assertNull(TreatmentTemplateInput().withdrawalDays)
    }

    @Test
    fun `TP-03 a task template needs a title, is due in 0 to 365 days, 0 by default, and keeps its person`() {
        val person = UUID.randomUUID()
        fun task(input: TaskTemplateInput) = TemplateInput(name = "Super", content = input).toEntity(testMeta(), position = 0)

        assertEquals(
            TemplateContent.Task("Add honey super", 7, person, "two frames"),
            task(TaskTemplateInput(" Add honey super ", dueInDays = 7, personId = person, notes = "two frames")).valid().content,
        )
        assertEquals(0, (task(TaskTemplateInput("x")).valid().content as TemplateContent.Task).dueInDays)
        task(TaskTemplateInput("x", dueInDays = 365)).valid()
        task(TaskTemplateInput(" ")).assertRejectedWithExactly(TITLE_MISSING)
        task(TaskTemplateInput("x", dueInDays = -1)).assertRejectedWithExactly(DUE_IN_DAYS_OUT_OF_RANGE)
        task(TaskTemplateInput("x", dueInDays = 366)).assertRejectedWithExactly(DUE_IN_DAYS_OUT_OF_RANGE)
    }

    @Test
    fun `TP-04 an inspection template holds any of the values of an inspection, at least one of them`() {
        fun inspection(input: InspectionTemplateInput) = TemplateInput(name = "Short", content = input).toEntity(testMeta(), position = 0)

        assertEquals(
            TemplateContent.Inspection(strength = Scale1to5(4), eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE),
            inspection(InspectionTemplateInput(strength = 4, eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE)).valid().content,
        )
        inspection(InspectionTemplateInput(notes = "calm")).valid()
        inspection(InspectionTemplateInput(eggsSeen = false)).valid()
        inspection(InspectionTemplateInput(notes = " ")).assertRejectedWithExactly(INSPECTION_TEMPLATE_EMPTY)
        inspection(InspectionTemplateInput(strength = 6)).assertRejectedWithExactly(STRENGTH_OUT_OF_RANGE)
    }

    @Test
    fun `TP-11 a template holds every required value unless it is a treatment without withdrawal days`() {
        assertFalse(treatment().valid().complete)
        assertTrue(treatment(oxalic.copy(withdrawalDays = 0)).valid().complete)
        assertTrue(TemplateInput(name = "x", content = TaskTemplateInput("x")).toEntity(testMeta(), position = 0).valid().complete)
    }

    @Test
    fun `TP-01 the form of a template shows its values again`() {
        val template = treatment(TreatmentTemplateInput("Oxalic acid", dose = "50 ml", lengthDays = 7, withdrawalDays = 0)).valid()

        val input = TemplateInput.of(template)

        assertEquals(TemplateInput("Trickle", false, TreatmentTemplateInput("Oxalic acid", "50 ml", 7, 0, null)), input)
    }

    @Test
    fun `BT-03 an inspection template holds the three traits, which alone make it complete, and rejects values outside 1 to 4`() {
        val content = InspectionTemplateInput(gentleness = 7, calmness = 6, swarmTendency = 8).toContent().valid() as TemplateContent.Inspection

        assertEquals(listOf(7, 6, 8), listOf(content.gentleness?.halves, content.calmness?.halves, content.swarmTendency?.halves))
        InspectionTemplateInput(calmness = 9).toContent().assertRejectedWith(ValidationError.TRAIT_OUT_OF_RANGE)
    }

    @Test
    fun `FD-12 a feeding template needs a feed, keeps the unit only for other, a product up to 40 characters and an amount of 0,01 to 100`() {
        fun template(content: TemplateContentInput) = TemplateInput("Futter", content = content).toEntity(testMeta(), 0)

        assertEquals(TemplateKind.FEEDING, template(FeedingTemplateInput(FeedKind.FONDANT, null, "Apifonda", 2_000, "  Winter ")).valid().kind)
        assertEquals(
            TemplateContent.Feeding(FeedKind.FONDANT, null, "Apifonda", 2_000, "Winter"),
            template(FeedingTemplateInput(FeedKind.FONDANT, FeedUnit.LITRE, " Apifonda ", 2_000, "  Winter ")).valid().content,
        )
        assertEquals(
            TemplateContent.Feeding(FeedKind.OTHER, FeedUnit.LITRE, null, null, null),
            template(FeedingTemplateInput(FeedKind.OTHER, FeedUnit.LITRE)).valid().content,
        )
        template(FeedingTemplateInput()).assertRejectedWithExactly(ValidationError.FEED_MISSING)
        template(FeedingTemplateInput(FeedKind.HONEY, product = "x".repeat(41))).assertRejectedWithExactly(ValidationError.FEEDING_PRODUCT_TOO_LONG)
        template(FeedingTemplateInput(FeedKind.HONEY, amountMilli = 1_005)).assertRejectedWithExactly(ValidationError.FEEDING_AMOUNT_INVALID)
        template(FeedingTemplateInput(FeedKind.HONEY, amountMilli = 100_010)).assertRejectedWithExactly(ValidationError.FEEDING_AMOUNT_INVALID)
    }

    @Test
    fun `FD-12 a saved feeding template opens as the same form`() {
        val saved = TemplateInput("Futter", true, FeedingTemplateInput(FeedKind.SYRUP_3_2, null, "Apiinvert", 5_000, "Herbst")).toEntity(testMeta(), 2).valid()

        assertEquals(TemplateInput("Futter", true, FeedingTemplateInput(FeedKind.SYRUP_3_2, null, "Apiinvert", 5_000, "Herbst")), TemplateInput.of(saved))
        assertTrue(saved.complete)
    }
}
