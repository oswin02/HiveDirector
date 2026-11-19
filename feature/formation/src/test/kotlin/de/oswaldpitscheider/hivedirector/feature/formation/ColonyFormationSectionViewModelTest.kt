package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.colonyFormation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// CF-10, CF-11: how a colony was formed and which colonies came from it.
class ColonyFormationSectionViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val formations = FakeColonyFormationRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde")
    private val ableger = colony("Ableger")
    private val zweiter = colony("Zweiter")
    private val gekauft = colony("Gekauft")

    init {
        colonies.colonies.value = listOf(linde, ableger, zweiter, gekauft)
        formations.formations.value = listOf(
            colonyFormation(ableger, FormationKind.BROOD_SPLIT, "2025-05-20", mother = linde),
            colonyFormation(zweiter, FormationKind.ARTIFICIAL_SWARM, "2026-06-01", mother = linde),
            colonyFormation(gekauft, FormationKind.PURCHASED, "2026-04-10", source = "Imker Huber"),
        )
    }

    private fun viewModel(colony: de.oswaldpitscheider.hivedirector.core.model.Colony) = ColonyFormationSectionViewModel(colony.meta.id, formations, colonies)

    @Test
    fun `CF-10 a colony shows how it was formed, with its mother colony`() {
        val origin = viewModel(ableger).state.value.origins.single()

        assertEquals(FormationKind.BROOD_SPLIT, origin.kind)
        assertEquals("Linde", origin.motherName)
        assertEquals(linde.meta.id, origin.motherId)
    }

    @Test
    fun `CF-10 a purchase shows its source and no mother colony`() {
        val origin = viewModel(gekauft).state.value.origins.single()

        assertEquals("Imker Huber", origin.source)
        assertNull(origin.motherId)
    }

    @Test
    fun `CF-10 the mother colony lists the colonies formed from it, newest first`() {
        val formed = viewModel(linde).state.value.formedFrom

        assertEquals(listOf("Zweiter", "Ableger"), formed.map { it.colonyName })
        assertEquals(listOf(FormationKind.ARTIFICIAL_SWARM, FormationKind.BROOD_SPLIT), formed.map { it.kind })
        assertTrue(viewModel(linde).state.value.origins.isEmpty())
    }

    @Test
    fun `CF-11 a mother colony that is deleted shows no name`() {
        colonies.colonies.value = listOf(ableger, zweiter, gekauft)

        val origin = viewModel(ableger).state.value.origins.single()

        assertNull(origin.motherName)
        assertEquals(linde.meta.id, origin.motherId)
    }

    @Test
    fun `CF-10 a colony without a formation shows nothing`() {
        val state = viewModel(colony("Alt")).state.value

        assertTrue(state.origins.isEmpty() && state.formedFrom.isEmpty())
    }
}
