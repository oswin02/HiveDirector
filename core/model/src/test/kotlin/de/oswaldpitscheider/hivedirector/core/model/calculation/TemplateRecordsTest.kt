package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// TP-05: a record from a template is an ordinary record of today.
class TemplateRecordsTest {

    private val colony = UUID.randomUUID()
    private val me = UUID.randomUUID()
    private val today = LocalDate.of(2026, 11, 5)

    @Test
    fun `TP-05 a treatment starts today, ends after its length and is made by this device's person`() {
        val oxalic = TemplateContent.Treatment("Oxalic acid", "50 ml", lengthDays = 7, withdrawalDays = 0, notes = "trickled")

        assertEquals(
            TreatmentInput(colony, today, LocalDate.of(2026, 11, 11), "Oxalic acid", "50 ml", 0, "trickled", me),
            TemplateRecords.treatment(oxalic, colony, today, me),
        )
    }

    @Test
    fun `TP-05 a treatment of one day has no end date, and missing withdrawal days stay empty (TP-11)`() {
        val oneDay = TemplateContent.Treatment("Oxalic acid", null, lengthDays = null, withdrawalDays = null, notes = null)

        assertEquals(TreatmentInput(colony, today, null, "Oxalic acid", personId = me), TemplateRecords.treatment(oneDay, colony, today, me))
    }

    @Test
    fun `TP-05 a task is due today plus its days, with the template's person, not this device's`() {
        val person = UUID.randomUUID()
        val superTask = TemplateContent.Task("Add honey super", dueInDays = 7, personId = person, notes = "two frames")

        assertEquals(
            TaskInput(colonyId = colony, dueDate = LocalDate.of(2026, 11, 12), title = "Add honey super", notes = "two frames", personId = person),
            TemplateRecords.task(superTask, colony, today),
        )
    }

    @Test
    fun `TP-05 an inspection of today takes the template's values and this device's person`() {
        val short = TemplateContent.Inspection(strength = Scale1to5(4), eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE, notes = "calm")

        assertEquals(
            InspectionInput(colony, today, strength = 4, eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE, notes = "calm", personId = me),
            TemplateRecords.inspection(short, colony, today, me),
        )
    }

    @Test
    fun `BT-03 an inspection made from a template takes its traits`() {
        val colony = UUID.randomUUID()
        val content = TemplateContent.Inspection(gentleness = TraitScore(8), calmness = TraitScore(7), swarmTendency = TraitScore(5))

        val input = TemplateRecords.inspection(content, colony, LocalDate.of(2026, 5, 1), personId = null)

        assertEquals(listOf(8, 7, 5), listOf(input.gentleness, input.calmness, input.swarmTendency))
    }

    @Test
    fun `FD-13 a feeding starts today with the values of the template and this device's person`() {
        val syrup = TemplateContent.Feeding(FeedKind.SYRUP_3_2, null, "Apiinvert", 5_000, "Herbst")

        assertEquals(
            FeedingInput(colony, today, FeedKind.SYRUP_3_2, null, "Apiinvert", 5_000, me, "Herbst"),
            TemplateRecords.feeding(syrup, colony, today, me),
        )
    }

    @Test
    fun `FD-13 the unit of a template of the feed other is kept`() {
        val other = TemplateContent.Feeding(FeedKind.OTHER, FeedUnit.LITRE, null, null, null)

        assertEquals(FeedingInput(colony, today, FeedKind.OTHER, FeedUnit.LITRE, personId = me), TemplateRecords.feeding(other, colony, today, me))
    }
}
