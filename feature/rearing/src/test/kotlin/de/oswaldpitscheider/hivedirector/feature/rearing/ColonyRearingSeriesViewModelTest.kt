package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// RS-32: the page of a colony formed with a queen cell of a rearing series.
class ColonyRearingSeriesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val rearing = FakeRearingRepository()
    private val queens = FakeQueenRepository()
    private val formations = FakeColonyFormationRepository()
    private val colonies = FakeColonyRepository()
    private val ableger = colony("Ableger")
    private val series = series("2026-1", "2026-10-10")
    private val formation = ColonyFormation(
        testMeta(), ableger.meta.id, FormationKind.BROOD_SPLIT, TODAY.minusDays(11), queenGiven = QueenGiven.CELL, rearingSeriesId = series.meta.id,
    )

    init {
        colonies.colonies.value = listOf(ableger)
        rearing.series.value = listOf(series)
        formations.formations.value = listOf(formation)
    }

    private fun viewModel(colonyId: UUID = ableger.meta.id) = ColonyRearingSeriesViewModel(
        colonyId, formations, rearing, queens, colonies, FakeRearingQueenRepository(rearing, queens, formations),
    )

    @Test
    fun `RS-32 the page of the new colony names the series and offers a queen while it has none`() {
        val viewModel = viewModel()
        assertEquals(ColonySeries(series.meta.id, "2026-1"), viewModel.state.value.series)
        assertTrue(viewModel.state.value.offersQueen)

        viewModel.createQueen()

        val queen = queens.queens.value.single()
        assertEquals(series.meta.id, queen.rearingSeriesId)
        // Day 12 after grafting is later than the formation.
        assertEquals(series.graftDate.plusDays(12), queens.assignments.value.single().from)
        assertFalse(viewModel.state.value.offersQueen)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `RS-32 a colony without a series cell shows nothing`() {
        assertNull(viewModel(UUID.randomUUID()).state.value.series)
    }

    @Test
    fun `RS-32 a deleted series or a colony that is not active offers no queen`() {
        colonies.colonies.value = listOf(ableger.copy(status = ColonyStatus.DEAD))
        assertFalse(viewModel().state.value.offersQueen)

        colonies.colonies.value = listOf(ableger)
        rearing.series.value = emptyList()
        val state = viewModel().state.value
        assertEquals(ColonySeries(series.meta.id, null), state.series)
        assertFalse(state.offersQueen)
    }
}
