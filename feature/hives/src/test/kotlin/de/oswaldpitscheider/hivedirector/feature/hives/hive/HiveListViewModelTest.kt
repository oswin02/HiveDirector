package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.testing.ownType
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class HiveListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository()
    private val colonies = FakeColonyRepository()
    private val computation = RecordingDispatcher()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val types = FakeOwnHiveTypeRepository(hives)
    private val typeSettings = FakeHiveTypeSettingRepository()
    private val viewModel by lazy { HiveListViewModel(hives, colonies, apiaries, types, typeSettings, computation) }

    @Test
    fun `the list is loading until the hives are read`() = runTest {
        viewModel.state.test {
            assertEquals(ScreenState.Loading, awaitItem())
        }
    }

    @Test
    fun `without hives the list is empty`() = runTest {
        viewModel.state.test {
            skipItems(1)
            hives.hives.value = emptyList()

            assertEquals(ScreenState.Empty, awaitItem())
        }
    }

    @Test
    fun `HM-15 and HM-34 each hive shows its display name, status and current colony or that it is empty`() = runTest {
        val v1 = hive("V-1", name = "Big blue")
        val v2 = hive("V-2", status = HiveStatus.RETIRED)
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(
            placement(linde, v2, from = "2026-04-01", to = "2026-05-01"),
            placement(linde, v1, from = "2026-05-01"),
        )

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(v2, v1)

            assertEquals(
                ScreenState.Content(
                    listOf(
                        HiveListItem(v1.meta.id, displayName = "Big blue", number = "V-1", retired = false, colonyName = "Linde"),
                        HiveListItem(v2.meta.id, displayName = "V-2", number = null, retired = true, colonyName = null),
                    ),
                ),
                awaitItem(),
            )
        }
    }

    @Test
    fun `HM-13 two hives with the same number from a sync are both listed with a warning`() = runTest {
        val first = hive("V-1")
        val twin = hive("v-1", name = "Twin")
        val other = hive("V-2")

        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(first, twin, other)

            val shared = (awaitItem() as ScreenState.Content).value.associate { it.id to it.sharedNumber }
            assertEquals(mapOf(first.meta.id to true, twin.meta.id to true, other.meta.id to false), shared)
        }
    }

    @Test
    fun `QR-10 hives are selected for labels by toggling them, and the selection can be cleared`() {
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        viewModel.toggleSelection(first)
        viewModel.toggleSelection(second)
        viewModel.toggleSelection(first)

        assertEquals(listOf(second), viewModel.selection.value)

        viewModel.clearSelection()

        assertEquals(emptyList<UUID>(), viewModel.selection.value)
    }

    @Test
    fun `QR-10 the selection keeps the order in which the hives were picked`() {
        val ids = List(3) { UUID.randomUUID() }

        ids.reversed().forEach(viewModel::toggleSelection)

        assertEquals(ids.reversed(), viewModel.selection.value)
    }

    @Test
    fun `LO-01 the hive list is built on the dispatcher for computations, not on the main thread`() = runTest {
        viewModel.state.test {
            hives.hives.value = emptyList()
            do { val item = awaitItem() } while (item == ScreenState.Loading)
            cancelAndIgnoreRemainingEvents()
        }

        org.junit.jupiter.api.Assertions.assertTrue(computation.dispatched > 0)
    }

    @Test
    fun `LO-06 the search finds hives by number or name, ignoring case, and the filter by apiary narrows them`() = runTest {
        val orchard = apiary("Obstwiese")
        val v1 = hive("V-1", name = "Große Blaue", apiaryId = orchard.meta.id)
        val v2 = hive("V-2")
        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(v1, v2)
            awaitItem()
            viewModel.setQuery("blau")
            assertEquals(listOf("Große Blaue"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
            viewModel.setQuery("v-")
            assertEquals(listOf("Große Blaue", "V-2"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
            viewModel.setApiary(orchard.meta.id)
            assertEquals(listOf("Große Blaue"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
        }
    }

    @Test
    fun `LO-07 hives are sorted naturally by number`() = runTest {
        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(hive("V-10"), hive("V-2"), hive("v-3"))

            assertEquals(listOf("V-2", "v-3", "V-10"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
        }
    }

    @Test
    fun `LO-13 the filter by apiary and Select all shown select all its active hives, keeping what was selected`() = runTest {
        val orchard = apiary("Obstwiese")
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        val old = hive("V-3", status = HiveStatus.RETIRED, apiaryId = orchard.meta.id)
        val elsewhere = hive("V-4")
        hives.hives.value = listOf(v1, v2, old, elsewhere)
        viewModel.state.test {
            do { val item = awaitItem() } while (item == ScreenState.Loading)
            viewModel.toggleSelection(elsewhere.meta.id)

            viewModel.setApiary(orchard.meta.id)
            viewModel.selectAllShown()

            assertEquals(listOf(elsewhere.meta.id, v1.meta.id, v2.meta.id), viewModel.selection.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `LF-19 Select all selects the hives the list shows, as searched and filtered`() = runTest {
        val orchard = apiary("Obstwiese")
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        val other = hive("V-3")
        hives.hives.value = listOf(v1, v2, other)
        viewModel.state.test {
            do { val item = awaitItem() } while (item == ScreenState.Loading)

            viewModel.selectAllShown()
            assertEquals(setOf(v1.meta.id, v2.meta.id, other.meta.id), viewModel.selection.value.toSet())

            viewModel.clearSelection()
            viewModel.setApiary(orchard.meta.id)
            viewModel.selectAllShown()
            assertEquals(listOf(v1.meta.id, v2.meta.id), viewModel.selection.value)

            viewModel.clearSelection()
            viewModel.setQuery("V-2")
            viewModel.selectAllShown()
            assertEquals(listOf(v2.meta.id), viewModel.selection.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `HT-05 HT-07 each row shows the hive's type, an own type by its current name`() = runTest {
        val warre = ownType("Warré")
        types.types.value = listOf(warre)
        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(hive("V-1", type = HiveType.ZANDER), hive("V-2", ownTypeId = warre.meta.id), hive("V-3"))
            assertEquals(
                listOf(HiveTypeLabel.Predefined(HiveType.ZANDER), HiveTypeLabel.Own("Warré"), null),
                (awaitItem() as ScreenState.Content).value.map { it.type },
            )
            types.types.value = listOf(warre.copy(name = "Warré flach"))
            assertEquals(HiveTypeLabel.Own("Warré flach"), (awaitItem() as ScreenState.Content).value[1].type)
        }
    }

    @Test
    fun `HT-08 the list is filtered by type together with the search and the apiary`() = runTest {
        val warre = ownType("Warré")
        val orchard = apiary("Obstwiese")
        types.types.value = listOf(warre)
        viewModel.state.test {
            skipItems(1)
            hives.hives.value = listOf(
                hive("V-1", type = HiveType.ZANDER, apiaryId = orchard.meta.id),
                hive("V-2", type = HiveType.ZANDER),
                hive("V-3", ownTypeId = warre.meta.id),
                hive("V-4"),
            )
            awaitItem()
            viewModel.setTypeFilter(HiveTypeChoice.Predefined(HiveType.ZANDER))
            assertEquals(listOf("V-1", "V-2"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
            viewModel.setApiary(orchard.meta.id)
            assertEquals(listOf("V-1"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
            viewModel.setApiary(null)
            awaitItem()
            viewModel.setTypeFilter(HiveTypeChoice.None)
            assertEquals(listOf("V-4"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
            viewModel.setTypeFilter(HiveTypeChoice.Own(warre.meta.id, "Warré"))
            assertEquals(listOf("V-3"), (awaitItem() as ScreenState.Content).value.map { it.displayName })
            viewModel.setTypeFilter(null)
            assertEquals(4, (awaitItem() as ScreenState.Content).value.size)
        }
        assertEquals(HiveType.entries.size + 2, viewModel.typeChoices.value.size)
    }

    @Test
    fun `LF-21 deleting the selected hives asks once with the number, then deletes all of them and clears the selection`() = runTest {
        val v1 = hive("V-1")
        val v2 = hive("V-2")
        val v3 = hive("V-3")
        hives.hives.value = listOf(v1, v2, v3)
        viewModel.state.test {
            do { val item = awaitItem() } while (item == ScreenState.Loading)
            viewModel.toggleSelection(v1.meta.id)
            viewModel.toggleSelection(v2.meta.id)

            viewModel.requestDelete()
            assertEquals(HiveListDelete.Confirm(2), viewModel.delete.value)
            assertEquals(emptyList<UUID>(), hives.deleted)

            viewModel.confirmDelete()
            assertEquals(setOf(v1.meta.id, v2.meta.id), hives.deleted.toSet())
            assertEquals(null, viewModel.delete.value)
            assertEquals(emptyList<UUID>(), viewModel.selection.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `LF-21 a selection with hives that hold a colony deletes nothing and says how many`() = runTest {
        val v1 = hive("V-1")
        val v2 = hive("V-2")
        val v3 = hive("V-3")
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        colonies.colonies.value = listOf(linde, akazie)
        colonies.placements.value = listOf(placement(linde, v2, from = "2026-05-01"), placement(akazie, v3, from = "2026-05-01"))
        hives.hives.value = listOf(v1, v2, v3)
        viewModel.state.test {
            do { val item = awaitItem() } while (item == ScreenState.Loading)
            listOf(v1, v2, v3).forEach { viewModel.toggleSelection(it.meta.id) }

            viewModel.requestDelete()

            assertEquals(HiveListDelete.Blocked(2), viewModel.delete.value)
            assertEquals(emptyList<UUID>(), hives.deleted)
            assertEquals(3, viewModel.selection.value.size)

            viewModel.dismissDelete()
            assertEquals(null, viewModel.delete.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `HT-11 the changed name of a predefined type shows in the rows and in the choices of the filter`() = runTest {
        typeSettings.settings.value = listOf(HiveTypeSetting(testMeta(), HiveType.DADANT, name = "Dadant 12"))
        hives.hives.value = listOf(hive("V-1").copy(type = HiveType.DADANT))

        viewModel.state.test {
            var item = awaitItem()
            while (item == ScreenState.Loading) item = awaitItem()
            val shown = (item as ScreenState.Content).value.single().type
            assertEquals(HiveTypeLabel.Predefined(HiveType.DADANT, "Dadant 12"), shown)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(HiveTypeChoice.Predefined(HiveType.DADANT, "Dadant 12"), viewModel.typeChoices.value.first())
    }
}
