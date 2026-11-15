package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// HQ-13, HQ-14: the form of a cleaning of the extraction room.
class CleaningEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val cleanings = FakeHarvestCleaningRepository()
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()

    private fun editOf(id: UUID? = null, date: LocalDate? = null) = CleaningEditViewModel(id, date, cleanings, persons, settings, TEST_CLOCK, TEST_ZONE)

    private fun CleaningEditViewModel.change(block: CleaningForm.() -> CleaningForm) = update(state.value.form.block())

    private fun existing(date: LocalDate = TODAY, agent: String = "Spülmittel", person: UUID? = null): HarvestCleaning =
        HarvestCleaning(testMeta(), date, setOf(CleaningItem.ROOM), setOf(CleaningCheck.LIDS), agent, person, "alt").also { cleanings.cleanings.value = cleanings.cleanings.value + it }

    @Test
    fun `HQ-13 a new cleaning starts today with this device's person and is saved with items, checks and agent`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        settings.myPerson.value = anna.meta.id
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.date)

        edit.change { copy(cleaned = setOf(CleaningItem.EQUIPMENT, CleaningItem.JARS), checked = setOf(CleaningCheck.RUST), agent = "Geschirrspülmittel", notes = "ok") }
        edit.save()

        assertTrue(edit.state.value.closed)
        val saved = cleanings.cleanings.value.single()
        assertEquals(setOf(CleaningItem.EQUIPMENT, CleaningItem.JARS), saved.cleaned)
        assertEquals(setOf(CleaningCheck.RUST), saved.checked)
        assertEquals(listOf("Geschirrspülmittel", anna.meta.id, "ok"), listOf(saved.agent, saved.personId, saved.notes))
    }

    @Test
    fun `HQ-15 a cleaning started from a day of the batch takes that day`() {
        val day = LocalDate.of(2026, 7, 12)

        assertEquals(day, editOf(date = day).state.value.form.date)
    }

    @Test
    fun `HQ-13 nothing chosen or no agent for a cleaned item shows an error and saves nothing`() {
        val edit = editOf()
        edit.save()
        assertEquals(ValidationError.CLEANING_EMPTY, edit.state.value.errors[CleaningField.ITEMS])
        assertFalse(edit.state.value.closed)

        edit.change { copy(cleaned = setOf(CleaningItem.ROOM)) }
        edit.save()
        assertEquals(ValidationError.AGENT_INVALID, edit.state.value.errors[CleaningField.AGENT])
        assertTrue(cleanings.cleanings.value.isEmpty())
    }

    @Test
    fun `HQ-13 a check alone is saved without an agent`() {
        val edit = editOf()
        edit.change { copy(checked = setOf(CleaningCheck.WASTE_BIN)) }

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals(null, cleanings.cleanings.value.single().agent)
    }

    @Test
    fun `HQ-14 the agents of earlier cleanings are offered, the latest first`() {
        existing(LocalDate.of(2026, 7, 1), "Bodenreiniger")
        existing(LocalDate.of(2026, 7, 10), "Spülmittel")

        assertEquals(listOf("Spülmittel", "Bodenreiniger"), editOf().state.value.agents)
    }

    @Test
    fun `HQ-13 a cleaning is opened with its values, changed, and deleted after asking`() {
        val own = existing()
        val edit = editOf(own.meta.id)
        assertEquals(setOf(CleaningItem.ROOM), edit.state.value.form.cleaned)
        assertEquals(setOf(CleaningCheck.LIDS), edit.state.value.form.checked)
        assertEquals("Spülmittel", edit.state.value.form.agent)

        edit.change { copy(agent = "Bodenreiniger") }
        edit.save()
        assertEquals("Bodenreiniger", cleanings.cleanings.value.single().agent)

        val again = editOf(own.meta.id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.dismissDelete()
        assertTrue(cleanings.cleanings.value.isNotEmpty())
        again.requestDelete()
        again.confirmDelete()
        assertTrue(cleanings.cleanings.value.isEmpty())
        assertTrue(again.state.value.closed)
    }
}
