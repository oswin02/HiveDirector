package de.oswaldpitscheider.hivedirector.feature.hives.colony

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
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
import kotlin.time.Duration.Companion.seconds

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
    private val queens = FakeQueenRepository()
    private val viewModel = ColonyListViewModel(colonies, hives, apiaries, inspections, treatments, settings, selection, queens, TEST_CLOCK, TEST_ZONE, computation)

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
    fun `QN-16 HM-23 LF-03 each colony carries the year of its current queen for the badge`() = runTest {
        val linde = colony("Linde")
        val young = queen(2026)
        colonies.colonies.value = listOf(linde)
        queens.queens.value = listOf(young)
        queens.assignments.value = listOf(queenAssignment(young, linde, "2026-05-01"))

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

        viewModel.state.test(timeout = SLOW) {
            skipItems(1)
            hives.hives.value = emptyList()
            val active = awaitState { it.filter == ColonyFilter.ACTIVE && it.names() == listOf("Linde") }
            assertEquals(listOf("Linde"), active.names())

            viewModel.setFilter(ColonyFilter.ALL)
            val all = awaitState { it.filter == ColonyFilter.ALL && it.names() == listOf("Linde", "Raps") }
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
    fun `LO-01 the colony list reads the latest inspection of each colony, not all inspections`() = runTest {
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()
            awaitItem()
        }
        assertEquals(0, inspections.allReads)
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
        viewModel.state.test(timeout = SLOW) {
            awaitState { it.content != ScreenState.Loading }
            viewModel.setQuery("lin")
            awaitState { it.names() == listOf("Linde") }
            viewModel.setQuery("v-1")
            awaitState { it.names() == listOf("V-12") }
        }
    }

    @Test
    fun `LO-06 the filter by apiary shows only the colonies of that apiary`() = runTest {
        searchData()
        val forest = apiaries.apiaries.value!!.first { it.name == "Waldrand" }
        viewModel.state.test(timeout = SLOW) {
            val first = awaitState { it.content != ScreenState.Loading }
            assertEquals(listOf("Obstwiese", "Waldrand"), first.apiaries.map { it.second })
            viewModel.setApiary(forest.meta.id)
            awaitState { it.names() == listOf("V-12") }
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
        viewModel.showApiary(orchard.meta.id)

        viewModel.state.test(timeout = SLOW) {
            awaitState { it.content != ScreenState.Loading }
            viewModel.toggleSelection(linde.meta.id)
            assertEquals(listOf(linde.meta.id), awaitState { it.selected == listOf(linde.meta.id) }.selected)

            viewModel.selectAll()
            assertEquals(listOf(linde.meta.id, akazie.meta.id), awaitState { it.selected.size == 2 }.selected)

            viewModel.clearSelection()
            assertEquals(emptyList<java.util.UUID>(), awaitState { it.selected.isEmpty() }.selected)
        }
    }

    @Test
    fun `WA-05 a colony with an inspection dated today that is not deleted is inspected today, whatever else was recorded`() = runTest {
        val today = colony("Heute")
        val yesterday = colony("Gestern")
        val deleted = colony("Gelöscht")
        val tomorrow = colony("Morgen")
        colonies.colonies.value = listOf(today, yesterday, deleted, tomorrow)
        val removed = inspection(deleted, TODAY.toString())
        inspections.inspections.value = listOf(
            inspection(today, TODAY.minusDays(3).toString()), inspection(today, TODAY.toString()),
            inspection(yesterday, TODAY.minusDays(1).toString()),
            removed.copy(meta = removed.meta.copy(deletedAt = removed.meta.updatedAt)),
            inspection(tomorrow, TODAY.plusDays(1).toString()),
        )

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()

            val marks = (awaitItem().content as ScreenState.Content).value.single().colonies.associate { (it.name ?: "") to it.inspectedToday }
            assertEquals(mapOf("Heute" to true, "Gestern" to false, "Gelöscht" to false, "Morgen" to false), marks)
        }
    }

    /** An apiary with the active colonies Linde (inspected today), Akazie and Raps (not), and a dead one inspected today. */
    private fun apiaryWithTodayInspections(): java.util.UUID {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        val v3 = hive("V-3", apiaryId = orchard.meta.id)
        val v4 = hive("V-4", apiaryId = orchard.meta.id)
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val raps = colony("Raps")
        val dead = colony("Tot", status = ColonyStatus.DEAD)
        colonies.colonies.value = listOf(linde, akazie, raps, dead)
        colonies.placements.value = listOf(
            placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"),
            placement(raps, v3, "2026-04-01"), placement(dead, v4, "2026-04-01"),
        )
        hives.hives.value = listOf(v1, v2, v3, v4)
        inspections.inspections.value = listOf(inspection(linde, TODAY.toString()), inspection(dead, TODAY.toString()), inspection(akazie, TODAY.minusDays(1).toString()))
        return orchard.meta.id
    }

    @Test
    fun `WA-06 the list of an apiary counts its active colonies inspected today, the list of all colonies and an empty apiary do not`() = runTest {
        val orchard = apiaryWithTodayInspections()
        viewModel.setApiary(orchard)

        viewModel.state.test {
            var latest: ColonyListState
            do { latest = awaitItem() } while (latest.content == ScreenState.Loading)
            assertEquals(TodayProgress(inspected = 1, of = 3), latest.todayProgress)

            viewModel.setApiary(null)
            assertNull(awaitItem().todayProgress)
        }
    }

    @Test
    fun `WA-06 an apiary without active colonies shows no count`() = runTest {
        val empty = apiary("Leer")
        apiaries.apiaries.value = listOf(empty)
        hives.hives.value = emptyList()
        viewModel.setApiary(empty.meta.id)

        viewModel.state.test {
            var latest: ColonyListState
            do { latest = awaitItem() } while (latest.content == ScreenState.Loading)
            assertNull(latest.todayProgress)
        }
    }

    @Test
    fun `WA-07 the filter Open today shows the active colonies without an inspection today, and the count follows the search`() = runTest {
        val orchard = apiaryWithTodayInspections()
        viewModel.setApiary(orchard)

        viewModel.state.test(timeout = SLOW) {
            awaitState { it.content != ScreenState.Loading }
            viewModel.setFilter(ColonyFilter.OPEN_TODAY)
            val open = awaitState { it.filter == ColonyFilter.OPEN_TODAY }
            assertEquals(listOf("Akazie", "Raps"), open.names().filterNotNull().sorted())

            // The count is about the whole apiary, whatever the search shows.
            viewModel.setQuery("Raps")
            val searched = awaitState { it.names() == listOf("Raps") }
            assertEquals(listOf("Raps"), searched.names())
            assertEquals(TodayProgress(inspected = 1, of = 3), searched.todayProgress)
        }
    }

    /** Two apiaries: Obstwiese with Linde and a dead colony, Waldrand with Akazie. */
    private fun twoApiaries(): Triple<java.util.UUID, java.util.UUID, List<java.util.UUID>> {
        val orchard = apiary("Obstwiese")
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        val v2 = hive("V-2", apiaryId = forest.meta.id)
        val v3 = hive("V-3", apiaryId = orchard.meta.id)
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val dead = colony("Tot", status = ColonyStatus.DEAD)
        colonies.colonies.value = listOf(linde, akazie, dead)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"), placement(dead, v3, "2026-04-01"))
        hives.hives.value = listOf(v1, v2, v3)
        return Triple(orchard.meta.id, forest.meta.id, listOf(linde.meta.id, akazie.meta.id, dead.meta.id))
    }

    @Test
    fun `WA-19 in the list of all colonies colonies of several apiaries are selected, without an apiary`() = runTest {
        val (_, _, ids) = twoApiaries()
        val (linde, akazie) = ids

        viewModel.state.test(timeout = SLOW) {
            awaitState { it.content != ScreenState.Loading }
            viewModel.toggleSelection(akazie)
            assertEquals(listOf(akazie), awaitState { it.selected == listOf(akazie) }.selected)

            viewModel.toggleSelection(linde)
            assertEquals(listOf(akazie, linde), awaitState { it.selected == listOf(akazie, linde) }.selected)
            assertNull(selection.selected.value?.apiaryId)

            viewModel.toggleSelection(akazie)
            assertEquals(listOf(linde), awaitState { it.selected == listOf(linde) }.selected)
        }
    }

    @Test
    fun `WA-19 Select all selects the active colonies the list shows, as searched and filtered`() = runTest {
        val (orchard, _, ids) = twoApiaries()
        val (linde, akazie) = ids

        viewModel.state.test(timeout = SLOW) {
            awaitState { it.content != ScreenState.Loading }
            viewModel.selectAll()
            assertEquals(setOf(linde, akazie), awaitState { it.selected.size == 2 }.selected.toSet())

            viewModel.clearSelection()
            awaitState { it.selected.isEmpty() }
            viewModel.setApiary(orchard)
            awaitState { it.apiaryId == orchard && it.names() == listOf("Linde") }
            viewModel.selectAll()
            assertEquals(listOf(linde), awaitState { it.selected == listOf(linde) }.selected)

            viewModel.clearSelection()
            awaitState { it.selected.isEmpty() }
            viewModel.setApiary(null)
            awaitState { it.apiaryId == null && it.names().size == 2 }
            viewModel.setQuery("Aka")
            awaitState { it.names() == listOf("Akazie") }
            viewModel.selectAll()
            assertEquals(listOf(akazie), awaitState { it.selected == listOf(akazie) }.selected)
        }
    }

    @Test
    fun `WA-19 a selection at an apiary does not count in the list of all colonies, and the next selection replaces it`() = runTest {
        val (orchard, _, ids) = twoApiaries()
        val (linde, akazie) = ids
        selection.add(orchard, listOf(linde))

        viewModel.state.test {
            var latest: ColonyListState
            do { latest = awaitItem() } while (latest.content == ScreenState.Loading)
            assertEquals(emptyList<java.util.UUID>(), latest.selected)

            viewModel.toggleSelection(akazie)
            assertEquals(listOf(akazie), awaitItem().selected)
        }
    }

    private fun item(colony: de.oswaldpitscheider.hivedirector.core.model.Colony, hiveName: String?, notes: List<ColonyNote> = emptyList()) =
        ColonyListItem(colony.meta.id, colony.name, hiveName, colony.status, queenYear = null, notes = notes)

    private fun ColonyListState.names() =
        (content as? ScreenState.Content)?.value.orEmpty().flatMap { group -> group.colonies.map { it.name } }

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

    @Test
    fun `LF-21 deleting the selected colonies asks once, then deletes all of them and clears the selection`() = runTest {
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        val birke = colony("Birke")
        colonies.colonies.value = listOf(linde, akazie, birke)
        hives.hives.value = emptyList()
        viewModel.state.test {
            do { val item = awaitItem() } while (item.content == ScreenState.Loading)
            viewModel.toggleSelection(linde.meta.id)
            viewModel.toggleSelection(akazie.meta.id)

            viewModel.requestDelete()
            do { val asking = awaitItem() } while (!asking.confirmingDelete)
            assertTrue(colonies.deleted.isEmpty())

            viewModel.confirmDelete()
            do { val after = awaitItem() } while (after.confirmingDelete || after.selected.isNotEmpty())
            assertEquals(setOf(linde.meta.id, akazie.meta.id), colonies.deleted.toSet())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `LF-21 cancelling the question deletes nothing and keeps the selection`() = runTest {
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        hives.hives.value = emptyList()
        viewModel.state.test {
            do { val item = awaitItem() } while (item.content == ScreenState.Loading)
            viewModel.toggleSelection(linde.meta.id)
            viewModel.requestDelete()
            do { val asking = awaitItem() } while (!asking.confirmingDelete)

            viewModel.dismissDelete()

            // The question and the selection may arrive in separate states; wait for the one that is meant.
            val state = awaitState { !it.confirmingDelete && it.selected.isNotEmpty() }
            assertEquals(listOf(linde.meta.id), state.selected)
            assertTrue(colonies.deleted.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** Waits for the state that is meant instead of counting emissions, which depends on timing under load. */
    private suspend fun ReceiveTurbine<ColonyListState>.awaitState(matches: (ColonyListState) -> Boolean): ColonyListState {
        var state = awaitItem()
        while (!matches(state)) state = awaitItem()
        return state
    }

    private companion object {
        val SLOW = 10.seconds
    }
}
