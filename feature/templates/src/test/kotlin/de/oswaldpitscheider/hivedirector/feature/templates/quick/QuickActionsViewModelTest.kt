package de.oswaldpitscheider.hivedirector.feature.templates.quick

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.SavedRecord
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateApplier
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.template
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// TP-10, TP-11: the quick actions on the colony detail.
class QuickActionsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val templates = FakeTemplateRepository()
    private val colonies = FakeColonyRepository()
    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val inspections = FakeInspectionRepository()
    private val settings = FakeSettingsRepository()
    private val linde = colony("Linde")
    private val me = UUID.randomUUID()

    init {
        colonies.colonies.value = listOf(linde)
        settings.myPerson.value = me
    }

    private fun quick(colonyId: UUID = linde.meta.id) =
        QuickActionsViewModel(colonyId, templates, colonies, FakeTemplateApplier(colonies, treatments, tasks, inspections), settings, TEST_CLOCK, TEST_ZONE)

    private val oxalic = template("Trickle", TemplateContent.Treatment("Oxalic acid", "50 ml", lengthDays = 3, withdrawalDays = 0), position = 0, quickAction = true)
    private val noDays = template("No days", TemplateContent.Treatment("Formic acid"), position = 1, quickAction = true)
    private val superTask = template("Super", TemplateContent.Task("Add super", dueInDays = 7), position = 2, quickAction = true)
    private val short = template("Short", TemplateContent.Inspection(strength = Scale1to5(4), queenSeen = true), position = 3, quickAction = true)
    private val plain = template("Plain", TemplateContent.Task("Not a quick action"), position = 4, quickAction = false)

    private fun withTemplates() {
        templates.templates.value = listOf(oxalic, noDays, superTask, short, plain)
    }

    @Test
    fun `TP-10 an active colony offers the templates marked as quick action in their order`() {
        withTemplates()

        val vm = quick()

        assertEquals(listOf("Trickle", "No days", "Super", "Short"), vm.state.value.actions.shown.map { it.name })
    }

    @Test
    fun `TP-10 a colony that is not active offers no quick actions`() {
        withTemplates()
        val dead = colony("Dead", ColonyStatus.DEAD)
        colonies.colonies.value = listOf(linde, dead)

        assertTrue(quick(dead.meta.id).state.value.actions.isEmpty)
    }

    @Test
    fun `TP-11 a treatment with its withdrawal days is saved at once, as an ordinary record of today by this device's person`() {
        withTemplates()
        val vm = quick()

        vm.run(oxalic)

        val saved = treatments.treatments.value.single()
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(TODAY, saved.date)
        assertEquals(TODAY.plusDays(2), saved.endDate)
        assertEquals("Oxalic acid", saved.product)
        assertEquals(0, saved.withdrawalDays)
        assertEquals(me, saved.personId)
        assertEquals(QuickActionOutcome.Saved("Trickle", AppliedRecord(linde.meta.id, SavedRecord.Treatment(saved.meta.id), saved.meta.version)), vm.state.value.outcome)
    }

    @Test
    fun `TP-11 a treatment without withdrawal days opens the form instead and saves nothing`() {
        withTemplates()
        val vm = quick()

        vm.run(noDays)

        assertEquals(emptyList<Any>(), treatments.treatments.value)
        assertEquals(QuickActionOutcome.OpenTreatmentForm(noDays.meta.id), vm.state.value.outcome)
    }

    @Test
    fun `TP-11 a task is saved at once for the colony, due today plus its days`() {
        withTemplates()
        val vm = quick()

        vm.run(superTask)

        val saved = tasks.tasks.value.single()
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(TODAY.plusDays(7), saved.dueDate)
        assertEquals("Add super", saved.title)
        assertEquals(QuickActionOutcome.Saved("Super", AppliedRecord(linde.meta.id, SavedRecord.Task(saved.meta.id), saved.meta.version)), vm.state.value.outcome)
    }

    @Test
    fun `TP-11 an inspection is saved at once with the values of the template and this device's person`() {
        withTemplates()
        val vm = quick()

        vm.run(short)

        val saved = inspections.inspections.value.single()
        assertEquals(TODAY, saved.date)
        assertEquals(Scale1to5(4), saved.strength)
        assertEquals(true, saved.queenSeen)
        assertEquals(me, saved.personId)
        assertEquals(QuickActionOutcome.Saved("Short", AppliedRecord(linde.meta.id, SavedRecord.Inspection(saved.meta.id), saved.meta.version)), vm.state.value.outcome)
    }

    @Test
    fun `TP-11 undo deletes the record that was just saved`() {
        withTemplates()
        val vm = quick()
        vm.run(oxalic)
        vm.run(superTask)
        vm.run(short)

        vm.undo(AppliedRecord(linde.meta.id, SavedRecord.Treatment(treatments.treatments.value.single().meta.id), 1))
        assertEquals(emptyList<Any>(), treatments.treatments.value)
        vm.undo(AppliedRecord(linde.meta.id, SavedRecord.Task(tasks.tasks.value.single().meta.id), 1))
        assertEquals(emptyList<Any>(), tasks.tasks.value)
        vm.undo(AppliedRecord(linde.meta.id, SavedRecord.Inspection(inspections.inspections.value.single().meta.id), 1))
        assertEquals(emptyList<Any>(), inspections.inspections.value)
        assertNull(vm.state.value.outcome)
    }

    @Test
    fun `TP-11 the message is shown once, then it is gone`() {
        withTemplates()
        val vm = quick()
        vm.run(superTask)

        vm.consumeOutcome()

        assertNull(vm.state.value.outcome)
    }

    @Test
    fun `TP-05 changing or deleting the template does not change the record`() {
        withTemplates()
        val vm = quick()
        vm.run(superTask)

        templates.templates.value = emptyList()

        assertEquals("Add super", tasks.tasks.value.single().title)
    }
}
