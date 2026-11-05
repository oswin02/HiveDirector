package de.oswaldpitscheider.hivedirector.feature.hives.colony

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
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
import org.junit.jupiter.api.Assertions.assertNull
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
    private val selection = ColonySelection()
    private val viewModel = ColonyListViewModel(colonies, hives, apiaries, inspections, treatments, settings, selection, TEST_CLOCK, TEST_ZONE, computation)

    @Test
    fun `LO-01 the colony list is built on the dispatcher for computations, not on the main thread`() = runTest {
        hives.hives.value = emptyList()

        viewModel.state.test {
            do { val item = awaitItem() } while (item.content == ScreenState.Loading)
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

    @Test
    fun `LO-07 apiaries are sorted naturally by name and colonies by the number of their hive`() = runTest {
        val nine = apiary("Stand 9")
        val ten = apiary("Stand 10")
        apiaries.apiaries.value = listOf(ten, nine)
        val v10 = hive("V-10", apiaryId = nine.meta.id)
        val v2 = hive("V-2", apiaryId = nine.meta.id)
        val v1 = hive("V-1", apiaryId = ten.meta.id)
        val akazie = colony("Akazie")
        val zeder = colony("Zeder")
        val linde = colony("Linde")
        colonies.colonies.value = listOf(akazie, linde, zeder)
        colonies.placements.value = listOf(placement(akazie, v10, "2026-04-01"), placement(zeder, v2, "2026-04-01"), placement(linde, v1, "2026-04-01"))

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(v1, v10, v2)

            val groups = (awaitItem().content as ScreenState.Content).value
            assertEquals(listOf("Stand 9", "Stand 10"), groups.map { it.apiaryName })
            assertEquals(listOf("Zeder", "Akazie"), groups.first().colonies.map { it.name })
        }
    }

    private fun searchData() {
        val orchard = apiary("Obstwiese")
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        val v7 = hive("V-7", apiaryId = orchard.meta.id)
        val v12 = hive("V-12", apiaryId = forest.meta.id)
        val linde = colony("Linde")
        val nameless = colony("ignored").copy(name = null)
        colonies.colonies.value = listOf(linde, nameless, colony("Akazie"))
        colonies.placements.value = listOf(placement(linde, v7, "2026-04-01"), placement(nameless, v12, "2026-04-01"))
        hives.hives.value = listOf(v7, v12)
    }

    @Test
    fun `LO-06 the search finds colonies by display name or hive number, ignoring case, while typing`() = runTest {
        searchData()
        viewModel.state.test {
            do { val item = awaitItem() } while (item.content == ScreenState.Loading)
            viewModel.setQuery("lin")
            assertEquals(listOf("Linde"), awaitItem().names())
            viewModel.setQuery("v-1")
            assertEquals(listOf("V-12"), awaitItem().names())
        }
    }

    @Test
    fun `LO-06 the filter by apiary shows only the colonies of that apiary`() = runTest {
        searchData()
        val forest = apiaries.apiaries.value!!.first { it.name == "Waldrand" }
        viewModel.state.test {
            val first = run { var s = awaitItem(); while (s.content == ScreenState.Loading) s = awaitItem(); s }
            assertEquals(listOf("Obstwiese", "Waldrand"), first.apiaries.map { it.second })
            viewModel.setApiary(forest.meta.id)
            assertEquals(listOf("V-12"), awaitItem().names())
        }
    }

    @Test
    fun `WA-08 at an apiary, colonies are selected by tapping, or all active ones at once`() = runTest {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        val v3 = hive("V-3", apiaryId = orchard.meta.id)
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val dead = colony("Tot", status = ColonyStatus.DEAD)
        colonies.colonies.value = listOf(linde, akazie, dead)
        colonies.placements.value = listOf(placement(linde, v2, "2026-04-01"), placement(akazie, v1, "2026-04-01"), placement(dead, v3, "2026-04-01"))
        hives.hives.value = listOf(v1, v2, v3)
        viewModel.setApiary(orchard.meta.id)

        viewModel.state.test {
            do { val item = awaitItem() } while (item.content == ScreenState.Loading)
            viewModel.toggleSelection(orchard.meta.id, linde.meta.id)
            assertEquals(listOf(linde.meta.id), awaitItem().selected)

            viewModel.selectAllActive(orchard.meta.id)
            assertEquals(listOf(linde.meta.id, akazie.meta.id), awaitItem().selected)

            viewModel.clearSelection()
            assertEquals(emptyList<java.util.UUID>(), awaitItem().selected)
        }
    }

    private fun item(colony: de.oswaldpitscheider.hivedirector.core.model.Colony, hiveName: String?, notes: List<ColonyNote> = emptyList()) =
        ColonyListItem(colony.meta.id, colony.name, hiveName, colony.status, queenYear = null, notes = notes)

    private fun ColonyListState.names() =
        (content as ScreenState.Content).value.flatMap { group -> group.colonies.map { it.name } }

    @Test
    fun `AL-10 the list of an apiary with coordinates offers navigation, the list of one without and of all apiaries does not`() = runTest {
        val orchard = apiary("Obstwiese").copy(latitude = 46.7152, longitude = 11.6562)
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        hives.hives.value = emptyList()

        suspend fun linkWith(apiaryId: java.util.UUID?): String? {
            viewModel.setApiary(apiaryId)
            var link: String? = "not read"
            viewModel.state.test {
                var item = awaitItem()
                while (item.content == ScreenState.Loading || item.apiaryId != apiaryId) item = awaitItem()
                link = item.navigateLink
                cancelAndIgnoreRemainingEvents()
            }
            return link
        }

        assertEquals("geo:46.7152,11.6562?q=46.7152,11.6562(Obstwiese)", linkWith(orchard.meta.id))
        assertNull(linkWith(forest.meta.id))
        assertNull(linkWith(null))
    }
}
