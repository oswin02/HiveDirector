package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class PutInColonyViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val empty = hive("V-1")
    private val other = hive("V-2")
    private val linde = colony("Linde")
    private val swarm = colony("Schwarm")
    private val dead = colony("Weg", status = ColonyStatus.DEAD)
    private val hives = FakeHiveRepository().apply { hives.value = listOf(empty, other) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde, swarm, dead)
        placements.value = listOf(placement(linde, other, "2026-04-01"))
    }

    private fun putIn() = PutInColonyViewModel(empty.meta.id, hives, colonies, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HM-39 offers the active colonies without a hive, with today as date`() {
        val state = putIn().state.value

        assertEquals("V-1", state.hiveName)
        assertEquals(listOf(swarm.meta.id), state.colonies.map { it.first })
        assertEquals(TODAY, state.date)
        assertFalse(state.canSave)
    }

    @Test
    fun `HM-39 the picked colony is placed in the hive from the chosen date`() {
        val viewModel = putIn()

        viewModel.selectColony(swarm.meta.id)
        viewModel.setDate(TODAY.minusDays(3))
        viewModel.save()

        val placement = colonies.placements.value.single { it.colonyId == swarm.meta.id }
        assertEquals(empty.meta.id, placement.hiveId)
        assertEquals(TODAY.minusDays(3), placement.from)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-36 a date in the future is rejected`() {
        val viewModel = putIn()

        viewModel.selectColony(swarm.meta.id)
        viewModel.setDate(TODAY.plusDays(1))
        viewModel.save()

        assertEquals(ValidationError.DATE_IN_FUTURE, viewModel.state.value.error)
        assertFalse(viewModel.state.value.closed)
    }
}
