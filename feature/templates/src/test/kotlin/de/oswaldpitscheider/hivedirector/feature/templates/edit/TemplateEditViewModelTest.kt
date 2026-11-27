package de.oswaldpitscheider.hivedirector.feature.templates.edit

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.template
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class TemplateEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val templates = FakeTemplateRepository()
    private val persons = FakePersonRepository()

    private fun editOf(id: UUID? = null) = TemplateEditViewModel(id, templates, persons)

    private fun TemplateEditViewModel.change(block: TemplateForm.() -> TemplateForm) = update(state.value.form.block())

    @Test
    fun `TP-01 TP-02 a new treatment template is saved with its name and fields`() {
        val edit = editOf()
        assertTrue(edit.state.value.isNew)
        edit.change { copy(name = "Trickle", product = "Oxalic acid", dose = "50 ml", lengthDays = "7", withdrawalDays = "0", quickAction = true) }

        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = templates.templates.value.single()
        assertEquals("Trickle", saved.name)
        assertTrue(saved.quickAction)
        assertEquals(TemplateContent.Treatment("Oxalic acid", "50 ml", 7, 0, null), saved.content)
    }

    @Test
    fun `TP-02 the withdrawal days start empty and stay empty unless entered, a length out of range shows a message`() {
        val edit = editOf()
        assertEquals("", edit.state.value.form.withdrawalDays)
        edit.change { copy(name = "Trickle", product = "Oxalic acid", lengthDays = "61") }

        edit.save()

        assertEquals(mapOf(TemplateField.LENGTH_DAYS to ValidationError.LENGTH_DAYS_OUT_OF_RANGE), edit.state.value.errors)
        edit.change { copy(lengthDays = "") }
        edit.save()
        assertEquals(TemplateContent.Treatment("Oxalic acid"), templates.templates.value.single().content)
    }

    @Test
    fun `TP-01 the kind is chosen for a new template only, an existing template shows its values`() {
        val trickle = template("Trickle", TemplateContent.Treatment("Oxalic acid", "50 ml", 7, 0, "slowly"), quickAction = true)
        templates.templates.value = listOf(trickle)
        val newEdit = editOf()
        assertTrue(newEdit.state.value.canChangeKind)

        val edit = editOf(trickle.meta.id)

        assertFalse(edit.state.value.canChangeKind)
        assertEquals(
            TemplateForm(TemplateKind.TREATMENT, "Trickle", true, product = "Oxalic acid", dose = "50 ml", lengthDays = "7", withdrawalDays = "0", notes = "slowly"),
            edit.state.value.form,
        )
    }

    @Test
    fun `TP-01 a name another template has and a missing name show a message at the name`() {
        templates.templates.value = listOf(template("Trickle"))
        val edit = editOf()

        edit.change { copy(name = " ", product = "x") }
        edit.save()
        assertEquals(mapOf(TemplateField.NAME to ValidationError.NAME_MISSING), edit.state.value.errors)

        edit.change { copy(name = "trickle") }
        edit.save()
        assertEquals(mapOf(TemplateField.NAME to ValidationError.TEMPLATE_NAME_TAKEN), edit.state.value.errors)
        assertFalse(edit.state.value.closed)
    }

    @Test
    fun `TP-03 a task template is due in 0 days by default and offers the active people`() {
        val hans = person("Hans")
        persons.persons.value = listOf(hans, person("Old", active = false))
        val edit = editOf()

        edit.change { copy(kind = TemplateKind.TASK, name = "Super", title = "Add honey super", personId = hans.meta.id) }
        assertEquals("0", edit.state.value.form.dueInDays)
        assertEquals(listOf(null, hans.meta.id), edit.state.value.persons.map { it.first })
        edit.save()

        assertEquals(TemplateContent.Task("Add honey super", 0, hans.meta.id, null), templates.templates.value.single().content)
    }

    @Test
    fun `TP-04 an inspection template needs at least one value`() {
        val edit = editOf()
        edit.change { copy(kind = TemplateKind.INSPECTION, name = "Short") }

        edit.save()
        assertEquals(mapOf(TemplateField.INSPECTION to ValidationError.INSPECTION_TEMPLATE_EMPTY), edit.state.value.errors)

        edit.change { copy(inspection = InspectionTemplateInput(strength = 4, queenSeen = true)) }
        edit.save()
        assertEquals(TemplateContent.Inspection(strength = Scale1to5(4), queenSeen = true), templates.templates.value.single().content)
    }

    @Test
    fun `TP-01 a template is deleted after confirming`() {
        val trickle = template("Trickle")
        templates.templates.value = listOf(trickle)
        val edit = editOf(trickle.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(edit.state.value.closed)
        assertEquals(emptyList<Any>(), templates.templates.value)
    }

    @Test
    fun `TP-03 TP-04 an existing task or inspection template shows its values`() {
        val hans = person("Hans")
        persons.persons.value = listOf(hans)
        val task = template("Super", TemplateContent.Task("Add honey super", 7, hans.meta.id, "two frames"))
        val short = template("Short", TemplateContent.Inspection(strength = Scale1to5(4), queenSeen = true, notes = "calm"))
        templates.templates.value = listOf(task, short)

        assertEquals(
            TemplateForm(TemplateKind.TASK, "Super", false, title = "Add honey super", dueInDays = "7", personId = hans.meta.id, notes = "two frames"),
            editOf(task.meta.id).state.value.form,
        )
        val inspection = editOf(short.meta.id).state.value.form
        assertEquals(listOf("calm", 4, true), listOf(inspection.notes, inspection.inspection.strength, inspection.inspection.queenSeen))
        assertEquals(null, inspection.inspection.notes)
    }

    @Test
    fun `TP-02 TP-03 a number that is no whole number shows a message at its field and saves nothing`() {
        val edit = editOf()
        edit.change { copy(name = "Trickle", product = "Oxalic acid", withdrawalDays = "2,5") }

        edit.save()

        assertEquals(mapOf(TemplateField.WITHDRAWAL_DAYS to ValidationError.NUMBER_INVALID_FORMAT), edit.state.value.errors)
        edit.change { copy(kind = TemplateKind.TASK, title = "Add honey super", withdrawalDays = "2,5", dueInDays = "x") }
        edit.save()
        assertEquals(mapOf(TemplateField.DUE_IN_DAYS to ValidationError.NUMBER_INVALID_FORMAT), edit.state.value.errors)
        assertTrue(templates.templates.value.isEmpty())
    }

    @Test
    fun `FD-12 a new feeding template is saved with its feed, product and amount`() {
        val edit = editOf()
        edit.change { copy(kind = TemplateKind.FEEDING, name = "Futterteig", quickAction = true, feed = FeedKind.FONDANT, product = " Apifonda ", amount = "2,5", notes = "Winter") }

        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = templates.templates.value.single()
        assertTrue(saved.quickAction)
        assertEquals(TemplateContent.Feeding(FeedKind.FONDANT, null, "Apifonda", 2_500, "Winter"), saved.content)
    }

    @Test
    fun `FD-12 the unit is chosen only for the feed other, and the amount may stay empty`() {
        val edit = editOf()
        edit.change { copy(kind = TemplateKind.FEEDING, name = "Eigen", feed = FeedKind.OTHER, feedUnit = FeedUnit.LITRE) }
        assertTrue(edit.state.value.unitChoosable)

        edit.save()

        assertEquals(TemplateContent.Feeding(FeedKind.OTHER, FeedUnit.LITRE, null, null, null), templates.templates.value.single().content)
        val fixed = editOf()
        fixed.change { copy(kind = TemplateKind.FEEDING, name = "Sirup", feed = FeedKind.SYRUP_3_2, feedUnit = FeedUnit.LITRE) }
        assertFalse(fixed.state.value.unitChoosable)
    }

    @Test
    fun `FD-12 a feeding template without a feed or with an amount out of range shows a message`() {
        val edit = editOf()
        edit.change { copy(kind = TemplateKind.FEEDING, name = "Futter") }
        edit.save()
        assertEquals(mapOf(TemplateField.FEED to ValidationError.FEED_MISSING), edit.state.value.errors)

        edit.change { copy(feed = FeedKind.HONEY, amount = "100,5") }
        edit.save()
        assertEquals(mapOf(TemplateField.AMOUNT to ValidationError.FEEDING_AMOUNT_INVALID), edit.state.value.errors)

        edit.change { copy(amount = "abc") }
        edit.save()
        assertEquals(mapOf(TemplateField.AMOUNT to ValidationError.FEEDING_AMOUNT_INVALID), edit.state.value.errors)
        assertTrue(templates.templates.value.isEmpty())
    }

    @Test
    fun `FD-12 a saved feeding template shows its values and keeps its kind`() {
        val teig = template("Teig", TemplateContent.Feeding(FeedKind.FONDANT, null, "Apifonda", 2_500, "Winter"), quickAction = true)
        templates.templates.value = listOf(teig)

        val edit = editOf(teig.meta.id)

        assertFalse(edit.state.value.canChangeKind)
        assertEquals(TemplateKind.FEEDING, edit.state.value.form.kind)
        assertEquals(FeedKind.FONDANT, edit.state.value.form.feed)
        assertEquals("Apifonda", edit.state.value.form.product)
        assertEquals("2,5", edit.state.value.form.amount.replace('.', ','))
        assertEquals("Winter", edit.state.value.form.notes)
    }
}
