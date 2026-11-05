package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTemplateRepository
import de.oswaldpitscheider.hivedirector.core.testing.template
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class InspectionEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val inspections = FakeInspectionRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }

    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val templates = FakeTemplateRepository()

    private fun editOf(id: UUID? = null) =
        InspectionEditViewModel(linde.meta.id, id, inspections, templates, colonies, persons, settings, TEST_CLOCK, TEST_ZONE)

    private fun InspectionEditViewModel.change(block: InspectionForm.() -> InspectionForm) = update(state.value.form.block())

    private val saved: Inspection get() = inspections.inspections.value.single()

    @Test
    fun `IN-01 an inspection is saved with only the date`() {
        val edit = editOf()

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals(TODAY, saved.date)
        assertNull(saved.strength)
        assertNull(saved.broodFrames)
        assertNull(saved.queenCells)
        assertNull(saved.notes)
    }

    @Test
    fun `IN-01 the screen shows the colony's name`() {
        assertEquals("Linde", editOf().state.value.colonyName)
    }

    @Test
    fun `IN-02 a new inspection starts with today's date`() {
        val state = editOf().state.value

        assertTrue(state.isNew)
        assertEquals(TODAY, state.form.date)
        assertEquals(TODAY, state.today)
    }

    @Test
    fun `IN-02 a date in the future is rejected and shown at the date`() {
        val edit = editOf()
        edit.change { copy(date = TODAY.plusDays(1)) }

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.DATE_IN_FUTURE, edit.state.value.errors[InspectionField.DATE])
        assertTrue(inspections.inspections.value.isEmpty())
    }

    @Test
    fun `IN-03 strength and food stores are saved as picked, empty means not assessed`() {
        val edit = editOf()
        edit.change { copy(strength = 4, foodStores = null) }

        edit.save()

        assertEquals(Scale1to5(4), saved.strength)
        assertNull(saved.foodStores)
    }

    @Test
    fun `IN-03 picking the chosen value again clears it`() {
        val edit = editOf()
        edit.pickStrength(3)
        edit.pickFoodStores(2)

        edit.pickStrength(3)
        edit.pickFoodStores(5)

        assertNull(edit.state.value.form.strength)
        assertEquals(5, edit.state.value.form.foodStores)
    }

    @Test
    fun `IN-04 brood frames from 0 to 30 are saved`() {
        val edit = editOf()
        edit.change { copy(broodFrames = "0") }

        edit.save()

        assertEquals(0, saved.broodFrames)
    }

    @Test
    fun `IN-04 brood frames above 30 are rejected and shown at the field`() {
        val edit = editOf()
        edit.change { copy(broodFrames = "31") }

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.BROOD_FRAMES_OUT_OF_RANGE, edit.state.value.errors[InspectionField.BROOD_FRAMES])
    }

    @Test
    fun `IN-04 brood frames that are not a whole number are rejected`() {
        val edit = editOf()
        edit.change { copy(broodFrames = "4,5") }

        edit.save()

        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, edit.state.value.errors[InspectionField.BROOD_FRAMES])
        assertTrue(inspections.inspections.value.isEmpty())
    }

    @Test
    fun `IN-05 queen cells offer every value and empty`() {
        assertEquals(listOf(null) + QueenCells.entries, InspectionEditViewModel.QUEEN_CELL_OPTIONS)
    }

    @Test
    fun `IN-05 the picked queen cells and observations are saved`() {
        val edit = editOf()
        edit.change { copy(queenCells = QueenCells.SWARM, eggsSeen = true, queenSeen = false, notes = " calm ") }

        edit.save()

        assertEquals(QueenCells.SWARM, saved.queenCells)
        assertEquals(true, saved.eggsSeen)
        assertEquals(false, saved.queenSeen)
        assertNull(saved.openBroodSeen)
        // IN-07: the repository input trims the text.
        assertEquals("calm", saved.notes)
    }

    @Test
    fun `IN-11 editing loads the inspection and saves the change as a new version`() {
        val existing = inspection(linde, date = "2026-10-20", strength = 3)
        inspections.inspections.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        assertFalse(edit.state.value.isNew)
        assertEquals(LocalDate.parse("2026-10-20"), edit.state.value.form.date)
        assertEquals(3, edit.state.value.form.strength)

        edit.change { copy(strength = 5) }
        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(existing.meta.id, saved.meta.id)
        assertEquals(Scale1to5(5), saved.strength)
        assertEquals(existing.meta.version + 1, saved.meta.version)
    }

    @Test
    fun `an inspection that no longer exists closes the screen`() {
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `deleting asks first and then removes the inspection`() {
        val existing = inspection(linde, date = "2026-10-20")
        inspections.inspections.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(inspections.inspections.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `WA-02 a new inspection gets this device's person, which can be changed`() {
        val hans = person("Hans")
        val anna = person("Anna")
        persons.persons.value = listOf(hans, anna)
        settings.myPerson.value = hans.meta.id
        val edit = editOf()
        assertEquals(hans.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, anna.meta.id, hans.meta.id), edit.state.value.persons.map { it.first })

        edit.change { copy(personId = anna.meta.id) }
        edit.save()

        assertEquals(anna.meta.id, saved.personId)
    }

    @Test
    fun `WA-02 an edited inspection keeps its person`() {
        val otto = person("Otto", active = false)
        persons.persons.value = listOf(otto)
        settings.myPerson.value = person("Hans").meta.id
        val stored = inspection(linde, TODAY.toString()).copy(personId = otto.meta.id)
        inspections.inspections.value = listOf(stored)

        val edit = editOf(stored.meta.id)

        assertEquals(otto.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, otto.meta.id), edit.state.value.persons.map { it.first })
    }

    private val short = template(
        "Short",
        TemplateContent.Inspection(
            strength = Scale1to5(4), broodFrames = 6, eggsSeen = true, queenSeen = true, queenCells = QueenCells.NONE,
            foodStores = Scale1to5(3), notes = "calm",
        ),
    )

    @Test
    fun `TP-12 the templates offered are the inspection templates, in their order`() {
        templates.templates.value = listOf(
            template("Trickle", position = 0),
            short.copy(position = 2),
            template("Other", TemplateContent.Inspection(queenSeen = false), position = 1),
        )

        assertEquals(listOf("Other", "Short"), editOf().state.value.templates.map { it.name })
    }

    @Test
    fun `TP-12 fill from template sets the values of the template in the empty fields`() {
        templates.templates.value = listOf(short)
        val edit = editOf()

        edit.fillFrom(short)

        val form = edit.state.value.form
        assertEquals(4, form.strength)
        assertEquals("6", form.broodFrames)
        assertEquals(true, form.eggsSeen)
        assertEquals(true, form.queenSeen)
        assertEquals(QueenCells.NONE, form.queenCells)
        assertEquals(3, form.foodStores)
        assertEquals("calm", form.notes)
        assertNull(form.openBroodSeen)
    }

    @Test
    fun `TP-12 fill from template leaves the fields already entered as they are`() {
        val edit = editOf()
        edit.change { copy(strength = 2, broodFrames = "8", queenSeen = false, notes = "windy", date = TODAY.minusDays(1)) }

        edit.fillFrom(short)

        val form = edit.state.value.form
        assertEquals(2, form.strength)
        assertEquals("8", form.broodFrames)
        assertEquals(false, form.queenSeen)
        assertEquals("windy", form.notes)
        assertEquals(TODAY.minusDays(1), form.date)
        // The empty ones are filled.
        assertEquals(true, form.eggsSeen)
        assertEquals(3, form.foodStores)
    }

    @Test
    fun `TP-12 a form filled from a template is saved like any other`() {
        val edit = editOf()

        edit.fillFrom(short)
        edit.save()

        assertEquals(Scale1to5(4), saved.strength)
        assertEquals(6, saved.broodFrames)
        assertEquals("calm", saved.notes)
    }
}
