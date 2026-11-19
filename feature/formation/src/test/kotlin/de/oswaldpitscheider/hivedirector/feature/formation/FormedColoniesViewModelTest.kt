package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.colonyFormation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// CF-12, CF-11: the list of the formed colonies.
class FormedColoniesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val formations = FakeColonyFormationRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde")
    private val ableger = colony("Ableger")
    private val schwarm = colony("Schwarm")
    private val kauf = colony("Zukauf")

    init {
        colonies.colonies.value = listOf(linde, ableger, schwarm, kauf)
        formations.formations.value = listOf(
            colonyFormation(ableger, FormationKind.BROOD_SPLIT, "2025-05-20", mother = linde, brood = 3),
            colonyFormation(schwarm, FormationKind.SWARM_CAUGHT, "2026-06-02"),
            colonyFormation(kauf, FormationKind.PURCHASED, "2026-04-10", source = "Imker Huber"),
        )
    }

    private fun viewModel() = FormedColoniesViewModel(formations, colonies)

    @Test
    fun `CF-12 the formations are listed newest first with date, kind, mother colony and new colony`() {
        val rows = viewModel().state.value.rows

        assertEquals(listOf("Schwarm", "Zukauf", "Ableger"), rows.map { it.colonyName })
        assertEquals(listOf(FormationKind.SWARM_CAUGHT, FormationKind.PURCHASED, FormationKind.BROOD_SPLIT), rows.map { it.kind })
        assertEquals("Linde", rows.last().motherName)
        assertNull(rows.first().motherId)
    }

    @Test
    fun `CF-12 the list is filtered by year and kind, the years are those that have formations`() {
        val view = viewModel()
        assertEquals(listOf(2026, 2025), view.state.value.years)

        view.setYear(2026)
        assertEquals(listOf("Schwarm", "Zukauf"), view.state.value.rows.map { it.colonyName })

        view.setKind(FormationKind.PURCHASED)
        assertEquals(listOf("Zukauf"), view.state.value.rows.map { it.colonyName })

        view.setYear(null)
        view.setKind(null)
        assertEquals(3, view.state.value.rows.size)
    }

    @Test
    fun `CF-11 a mother colony that is deleted shows no name and the formation stays`() {
        colonies.colonies.value = listOf(ableger, schwarm, kauf)

        val row = viewModel().state.value.rows.single { it.colonyName == "Ableger" }

        assertEquals(formations.formations.value.first { it.colonyId == ableger.meta.id }.motherColonyId, row.motherId)
        assertNull(row.motherName)
    }
}
