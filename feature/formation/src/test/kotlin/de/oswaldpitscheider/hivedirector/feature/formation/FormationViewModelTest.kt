package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.colonyFormation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// CF-13: the page of a formation.
class FormationViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val formations = FakeColonyFormationRepository()
    private val colonies = FakeColonyRepository()
    private val queens = FakeQueenRepository()
    private val linde = colony("Linde")
    private val ableger = colony("Ableger")
    private val saved = colonyFormation(ableger, FormationKind.BROOD_SPLIT, "2026-05-20", mother = linde, brood = 3, food = 2, notes = "stark")

    init {
        colonies.colonies.value = listOf(linde, ableger)
        formations.formations.value = listOf(saved)
    }

    private fun viewModel(id: UUID = saved.meta.id) = FormationViewModel(id, formations, colonies, queens, TEST_CLOCK, TEST_ZONE)

    private fun FormationViewModel.change(block: FormationChangeForm.() -> FormationChangeForm) = update(state.value.form.block())

    @Test
    fun `CF-13 the latest date that can be picked is today by the clock of the app`() {
        assertEquals(TODAY, viewModel().state.value.today)
    }

    @Test
    fun `CF-13 the page shows the formation with the names of its mother colony and its colony`() {
        val state = viewModel().state.value

        assertEquals(FormationKind.BROOD_SPLIT, state.formation?.kind)
        assertEquals("Linde", state.motherName)
        assertEquals("Ableger", state.colonyName)
        assertEquals(LocalDate.parse("2026-05-20"), state.form.date)
        assertEquals("3", state.form.broodFrames)
        assertEquals("stark", state.form.notes)
    }

    @Test
    fun `CF-13 the date, the combs, the source and the notes change, kind and mother colony stay`() {
        val view = viewModel()
        view.change { copy(date = LocalDate.parse("2026-05-21"), broodFrames = "5", foodFrames = "", notes = "sehr stark") }

        view.save()

        assertTrue(view.state.value.closed)
        val changed = formations.formations.value.single()
        assertEquals(LocalDate.parse("2026-05-21"), changed.date)
        assertEquals(5, changed.broodFrames)
        assertEquals(null, changed.foodFrames)
        assertEquals("sehr stark", changed.notes)
        assertEquals(FormationKind.BROOD_SPLIT, changed.kind)
        assertEquals(linde.meta.id, changed.motherColonyId)
    }

    @Test
    fun `CF-13 a number that is no number and combs out of range show their error at the field`() {
        val view = viewModel()
        view.change { copy(broodFrames = "abc") }
        view.save()
        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, view.state.value.errors[FormationPageField.FRAMES])

        view.change { copy(broodFrames = "31") }
        view.save()
        assertEquals(ValidationError.FORMATION_FRAMES_OUT_OF_RANGE, view.state.value.errors[FormationPageField.FRAMES])
        assertFalse(view.state.value.closed)
    }

    @Test
    fun `CF-13 CF-11 a deletion asks first and removes only the record, not the colony`() {
        val view = viewModel()

        view.requestDelete()
        assertTrue(view.state.value.confirmingDelete)
        view.dismissDelete()
        assertTrue(formations.formations.value.isNotEmpty())
        view.requestDelete()
        view.confirmDelete()

        assertTrue(formations.formations.value.isEmpty())
        assertTrue(view.state.value.closed)
        assertTrue(colonies.colonies.value.any { it.meta.id == ableger.meta.id })
    }

    @Test
    fun `CF-13 a formation that is not there closes the page`() {
        assertTrue(viewModel(UUID.randomUUID()).state.value.closed)
    }
}
