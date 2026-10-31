package de.oswaldpitscheider.hivedirector.feature.hives.colony

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.feature.hives.apiary
import de.oswaldpitscheider.hivedirector.feature.hives.apiary.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.feature.hives.colony
import de.oswaldpitscheider.hivedirector.feature.hives.hive
import de.oswaldpitscheider.hivedirector.feature.hives.hive.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.feature.hives.hive.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.feature.hives.placement
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ColonyListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val viewModel = ColonyListViewModel(colonies, hives, apiaries)

    @Test
    fun `the list is loading until the colonies and hives are read`() = runTest {
        viewModel.state.test {
            assertEquals(ScreenState.Loading, awaitItem().content)
        }
    }

    @Test
    fun `without colonies the list is empty`() = runTest {
        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()

            assertEquals(ScreenState.Empty, awaitItem().content)
        }
    }

    @Test
    fun `colonies are grouped by the apiary of their hive, colonies without one come last`() = runTest {
        val orchard = apiary("Obstwiese")
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        val v1 = hive("V-1", name = "Big blue", apiaryId = forest.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        val akazie = colony("Akazie")
        val linde = colony("Linde")
        val raps = colony("Raps")
        colonies.colonies.value = listOf(akazie, linde, raps)
        colonies.placements.value = listOf(placement(akazie, v1, from = "2026-04-01"), placement(linde, v2, from = "2026-04-01"))

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(v1, v2)

            assertEquals(
                ScreenState.Content(
                    listOf(
                        ColonyGroup("Obstwiese", listOf(item(linde, hiveName = "V-2"))),
                        ColonyGroup("Waldrand", listOf(item(akazie, hiveName = "Big blue"))),
                        ColonyGroup(null, listOf(item(raps, hiveName = null))),
                    ),
                ),
                awaitItem().content,
            )
        }
    }

    @Test
    fun `HM-23 each colony shows the marking colour of its queen`() = runTest {
        val linde = colony("Linde", queenYear = 2026)
        colonies.colonies.value = listOf(linde)

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()

            val item = (awaitItem().content as ScreenState.Content).value.single().colonies.single()
            assertEquals(QueenColour.WHITE, item.queenColour)
        }
    }

    @Test
    fun `only active colonies are shown at first, all of them after choosing all`() = runTest {
        val linde = colony("Linde")
        val raps = colony("Raps", status = ColonyStatus.DEAD)
        colonies.colonies.value = listOf(linde, raps)

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()
            val active = awaitItem()
            assertEquals(ColonyFilter.ACTIVE, active.filter)
            assertEquals(listOf("Linde"), active.names())

            viewModel.setFilter(ColonyFilter.ALL)
            val all = awaitItem()
            assertEquals(ColonyFilter.ALL, all.filter)
            assertEquals(listOf("Linde", "Raps"), all.names())
        }
    }

    private fun item(colony: de.oswaldpitscheider.hivedirector.core.model.Colony, hiveName: String?) =
        ColonyListItem(colony.meta.id, colony.name, hiveName, colony.status, queenColour = null)

    private fun ColonyListState.names() =
        (content as ScreenState.Content).value.flatMap { group -> group.colonies.map { it.name } }
}
