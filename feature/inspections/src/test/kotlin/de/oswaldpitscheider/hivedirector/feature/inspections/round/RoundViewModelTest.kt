package de.oswaldpitscheider.hivedirector.feature.inspections.round

import de.oswaldpitscheider.hivedirector.core.model.RoundSession
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class RoundViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val orchard = apiary("Obstwiese")
    private val v2 = hive("V-2", apiaryId = orchard.meta.id)
    private val v10 = hive("V-10", apiaryId = orchard.meta.id)
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde, akazie)
        placements.value = listOf(placement(linde, v10, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
    }
    private val hives = FakeHiveRepository().apply { hives.value = listOf(v2, v10) }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = listOf(orchard) }
    private val session = RoundSession()

    private fun roundOf() = RoundViewModel(orchard.meta.id, session, colonies, hives, apiaries)

    @Test
    fun `WA-05 opening the round starts it at the first colony by hive number, with its position`() {
        val state = roundOf().state.value

        assertEquals("Obstwiese", state.apiaryName)
        assertEquals(akazie.meta.id, state.current)
        assertEquals("Akazie", state.currentName)
        assertEquals(1 to 2, state.position)
        assertEquals(orchard.meta.id, session.round.value?.apiaryId)
    }

    @Test
    fun `WA-05 save and next and skip go on, back ends the round`() {
        val vm = roundOf()

        vm.saved()
        assertEquals(linde.meta.id, vm.state.value.current)
        assertEquals(2 to 2, vm.state.value.position)

        vm.end()
        assertNull(session.round.value)
    }

    @Test
    fun `WA-06 a running round of the apiary goes on where it is, e g after a scan`() {
        roundOf().saved()

        assertEquals(linde.meta.id, roundOf().state.value.current)
    }

    @Test
    fun `WA-07 at the end the summary names the colonies inspected and skipped`() {
        val vm = roundOf()

        vm.skip()
        vm.saved()

        val state = vm.state.value
        assertTrue(state.finished)
        assertEquals(listOf("Linde"), state.inspected.map { it.name })
        assertEquals(listOf(akazie.meta.id to "Akazie"), state.skipped.map { it.id to it.name })
    }
}
