package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ColonyPagerViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository()
    private val computation = RecordingDispatcher()

    private val orchard = apiary("Obstwiese")
    private val forest = apiary("Waldrand")
    private val akazie = colony("Akazie")
    private val linde = colony("Linde")
    private val birke = colony("Birke")
    private val raps = colony("Raps")
    private val tanne = colony("Tanne", status = ColonyStatus.DEAD)

    init {
        apiaries.apiaries.value = listOf(forest, orchard)
        val v1 = hive("V-1", apiaryId = forest.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        val v10 = hive("V-10", apiaryId = orchard.meta.id)
        val v3 = hive("V-3", apiaryId = orchard.meta.id)
        hives.hives.value = listOf(v1, v2, v10, v3)
        colonies.colonies.value = listOf(akazie, linde, birke, raps, tanne)
        colonies.placements.value = listOf(
            placement(akazie, v1, from = "2026-04-01"),
            placement(linde, v10, from = "2026-04-01"),
            placement(birke, v2, from = "2026-04-01"),
            placement(tanne, v3, from = "2026-04-01"),
        )
    }

    private fun pager(scope: ColonyScope) = ColonyPagerViewModel(scope, colonies, hives, apiaries, computation)

    @Test
    fun `HM-46 all colonies are swiped grouped by apiary as the list shows them, the ones without an apiary last`() {
        val order = pager(ColonyScope(null, includeInactive = false)).order.value

        // Obstwiese by hive number V-2, V-10 (LO-07), then Waldrand, then the colony without a hive.
        assertEquals(listOf(birke, linde, akazie, raps).map { it.meta.id }, order)
    }

    @Test
    fun `HM-46 the colonies of one apiary are swiped in the order of its list`() {
        val order = pager(ColonyScope(orchard.meta.id, includeInactive = false)).order.value

        assertEquals(listOf(birke, linde).map { it.meta.id }, order)
    }

    @Test
    fun `HM-46 the filter all adds the dead colonies, active leaves them out`() {
        val all = pager(ColonyScope(orchard.meta.id, includeInactive = true)).order.value

        assertEquals(listOf(birke, tanne, linde).map { it.meta.id }, all)
    }

    @Test
    fun `HM-46 the order stays as it was when the detail was opened while records change`() {
        val viewModel = pager(ColonyScope(orchard.meta.id, includeInactive = false))
        val before = viewModel.order.value

        colonies.colonies.value = colonies.colonies.value.filter { it != linde }

        assertEquals(before, viewModel.order.value)
    }

    @Test
    fun `LO-01 the order is built on the dispatcher for computations`() {
        pager(ColonyScope(null, includeInactive = false))

        assertTrue(computation.dispatched > 0)
    }
}
