package de.oswaldpitscheider.hivedirector.feature.hives.colony

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import de.oswaldpitscheider.hivedirector.core.testing.placement
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ColonyListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val inspections = FakeInspectionRepository()
    private val treatments = FakeTreatmentRepository()
    private val settings = FakeSettingsRepository()
    private val computation = RecordingDispatcher()
    private val viewModel = ColonyListViewModel(colonies, hives, apiaries, inspections, treatments, settings, TEST_CLOCK, TEST_ZONE, computation)

    @Test
    fun `LO-01 the colony list is built on the dispatcher for computations, not on the main thread`() = runTest {
        hives.hives.value = emptyList()

        viewModel.state.test {
            while (awaitItem().content == ScreenState.Loading) Unit
            cancelAndIgnoreRemainingEvents()
        }

        assertTrue(computation.dispatched > 0)
    }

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
                        // Placed on 1 April and never inspected, so their inspection is overdue (LF-05).
                        ColonyGroup("Obstwiese", listOf(item(linde, hiveName = "V-2", notes = listOf(ColonyNote.InspectionOverdue)))),
                        ColonyGroup("Waldrand", listOf(item(akazie, hiveName = "Big blue", notes = listOf(ColonyNote.InspectionOverdue)))),
                        ColonyGroup(null, listOf(item(raps, hiveName = null))),
                    ),
                ),
                awaitItem().content,
            )
        }
    }

    @Test
    fun `HM-23 LF-03 each colony carries its queen year for the badge`() = runTest {
        val linde = colony("Linde", queenYear = 2026)
        colonies.colonies.value = listOf(linde)

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()

            val item = (awaitItem().content as ScreenState.Content).value.single().colonies.single()
            assertEquals(2026, item.queenYear)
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

    @Test
    fun `LF-04 LF-05 each colony carries the age and strength of its latest inspection and its notes`() = runTest {
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        inspections.inspections.value = listOf(inspection(linde, TODAY.minusDays(4).toString(), strength = 4))
        treatments.treatments.value = listOf(treatment(linde, TODAY.minusDays(2).toString(), withdrawalDays = 14))

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()

            val item = (awaitItem().content as ScreenState.Content).value.single().colonies.single()
            assertEquals(InspectionAge(InspectionAge.Unit.DAYS, 4), item.inspectionAge)
            assertEquals(4, item.strength)
            // Autumn interval 14 days: the next inspection is due in 10 days, not noted yet.
            assertEquals(listOf(ColonyNote.Withdrawal(TODAY.plusDays(12))), item.notes)
        }
    }

    private fun item(colony: de.oswaldpitscheider.hivedirector.core.model.Colony, hiveName: String?, notes: List<ColonyNote> = emptyList()) =
        ColonyListItem(colony.meta.id, colony.name, hiveName, colony.status, queenYear = null, notes = notes)

    private fun ColonyListState.names() =
        (content as ScreenState.Content).value.flatMap { group -> group.colonies.map { it.name } }
}
