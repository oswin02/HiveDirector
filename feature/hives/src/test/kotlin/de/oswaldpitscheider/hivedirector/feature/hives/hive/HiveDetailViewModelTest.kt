package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.testing.ownType
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeLabel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.QrCode
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class HiveDetailViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository()
    private val colonies = FakeColonyRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private val types = FakeOwnHiveTypeRepository(hives)

    private fun detailOf(id: UUID) = HiveDetailViewModel(id, hives, colonies, apiaries, types)

    private val HiveDetailViewModel.detail get() = (state.value.content as ScreenState.Content).value

    @Test
    fun `HM-39 an empty hive that is not retired offers to put in a colony, an existing one only when there is one`() {
        val empty = hive("V-1")
        val occupied = hive("V-2")
        val retired = hive("V-3", status = HiveStatus.RETIRED)
        val linde = colony("Linde")
        hives.hives.value = listOf(empty, occupied, retired)
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, occupied, "2026-04-01"))

        assertTrue(detailOf(empty.meta.id).detail.canPutInColony)
        assertFalse(detailOf(empty.meta.id).detail.hasColonyWithoutHive)
        assertFalse(detailOf(occupied.meta.id).detail.canPutInColony)
        assertFalse(detailOf(retired.meta.id).detail.canPutInColony)

        colonies.colonies.value = listOf(linde, colony("Schwarm"))
        assertTrue(detailOf(empty.meta.id).detail.hasColonyWithoutHive)
    }

    @Test
    fun `LO-08 a colony without a name counts as living in the hive and is not shown as deleted`() {
        val v1 = hive("V-1")
        val nameless = colony("x").copy(name = null)
        hives.hives.value = listOf(v1)
        colonies.colonies.value = listOf(nameless)
        val gone = colony("Weg")
        colonies.placements.value = listOf(placement(nameless, v1, "2026-04-01"), placement(gone, v1, "2025-04-01", to = "2026-03-01"))

        val detail = detailOf(v1.meta.id).detail

        assertEquals(nameless.meta.id, detail.currentColonyId)
        assertFalse(detail.canPutInColony)
        assertEquals(listOf(false, true), detail.history.map { it.deleted })
    }

    @Test
    fun `HM-43 the hive detail shows the latest three placements and stays, show all shows the rest in place`() {
        val v1 = hive("V-1")
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        hives.hives.value = listOf(v1)
        val years = listOf("2022", "2023", "2024", "2025")
        val gone = years.map { colony("Volk $it") }
        colonies.colonies.value = gone
        colonies.placements.value = years.mapIndexed { i, y -> placement(gone[i], v1, "$y-04-01", to = "$y-10-01") }
        hives.stays.value = years.map { stay(v1, orchard, from = "$it-04-01", to = "$it-10-01") }
        val viewModel = detailOf(v1.meta.id)

        assertEquals(3, viewModel.detail.history.size)
        assertEquals(LocalDate.parse("2025-04-01"), viewModel.detail.history.first().from)
        assertTrue(viewModel.detail.morePlacements)
        assertEquals(3, viewModel.detail.stays.size)
        assertTrue(viewModel.detail.moreStays)

        viewModel.showAllPlacements()
        viewModel.showAllStays()

        assertEquals(4, viewModel.detail.history.size)
        assertFalse(viewModel.detail.morePlacements)
        assertEquals(4, viewModel.detail.stays.size)
        assertFalse(viewModel.detail.moreStays)
    }

    @Test
    fun `HM-14 a new hive shows its QR code right away`() = runTest {
        hives.hives.value = emptyList()
        val created = (hives.create(HiveInput(number = "V-014")) as WriteResult.Saved).value

        val viewModel = detailOf(created.meta.id)

        assertEquals(QrCode.encode(created), viewModel.detail.qrContent)
    }

    @Test
    fun `HM-15 the detail shows the display name, number, apiary and status`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val v1 = hive("V-1", name = "Big blue", status = HiveStatus.RETIRED, apiaryId = orchard.meta.id)
        hives.hives.value = listOf(v1)

        val detail = detailOf(v1.meta.id).detail

        assertEquals("Big blue", detail.displayName)
        assertEquals("V-1", detail.number)
        assertEquals("Obstwiese", detail.apiaryName)
        assertTrue(detail.retired)
    }

    @Test
    fun `HM-13 a hive whose number another hive shares after a sync shows a warning`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1, hive("v-1"))
        colonies.colonies.value = emptyList()
        colonies.placements.value = emptyList()

        val viewModel = detailOf(v1.meta.id)

        assertEquals(true, viewModel.detail.sharedNumber)
    }

    @Test
    fun `HM-34 an empty hive says so and shows its placement history`() {
        val v1 = hive("V-1")
        val linde = colony("Linde")
        hives.hives.value = listOf(v1)
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01", to = "2026-06-15"))

        val detail = detailOf(v1.meta.id).detail

        assertNull(detail.currentColony)
        assertEquals(
            listOf(PlacementRow("Linde", LocalDate.parse("2026-04-01"), LocalDate.parse("2026-06-15"))),
            detail.history,
        )
    }

    @Test
    fun `HM-34 an occupied hive shows its colony and the history newest first`() {
        val v1 = hive("V-1")
        val linde = colony("Linde")
        val akazie = colony("Akazie")
        hives.hives.value = listOf(v1)
        colonies.colonies.value = listOf(linde, akazie)
        colonies.placements.value = listOf(
            placement(linde, v1, from = "2026-04-01", to = "2026-06-15"),
            placement(akazie, v1, from = "2026-06-20"),
        )

        val detail = detailOf(v1.meta.id).detail

        assertEquals("Akazie", detail.currentColony)
        assertEquals(listOf("Akazie", "Linde"), detail.history.map { it.colonyName })
    }

    @Test
    fun `WA-11 the hive shows its apiaries newest first, a deleted one as such`() {
        val forest = apiary("Waldrand")
        val gone = apiary("Heide")
        apiaries.apiaries.value = listOf(forest)
        val v1 = hive("V-1", apiaryId = forest.meta.id)
        hives.hives.value = listOf(v1)
        hives.stays.value = listOf(
            stay(v1, gone, from = "2026-03-01", to = "2026-06-15"),
            stay(v1, forest, from = "2026-06-15"),
        )

        val detail = detailOf(v1.meta.id).detail

        assertEquals(
            listOf(StayRow("Waldrand", LocalDate.parse("2026-06-15"), null), StayRow(null, LocalDate.parse("2026-03-01"), LocalDate.parse("2026-06-15"))),
            detail.stays,
        )
    }

    @Test
    fun `HM-16 an occupied hive cannot be deleted and the app explains why`() {
        val v1 = hive("V-1")
        val linde = colony("Linde")
        hives.hives.value = listOf(v1)
        hives.occupied += v1.meta.id
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        val viewModel = detailOf(v1.meta.id)

        viewModel.requestDelete()

        assertTrue(viewModel.state.value.deleteBlocked)
        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(hives.deleted.isEmpty())
    }

    @Test
    fun `HM-18 an empty hive is deleted after confirmation and the screen closes`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val viewModel = detailOf(v1.meta.id)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertEquals(listOf(v1.meta.id), hives.deleted)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `a cancelled deletion keeps the hive`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val viewModel = detailOf(v1.meta.id)

        viewModel.requestDelete()
        viewModel.dismissDialog()

        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(hives.deleted.isEmpty())
    }

    @Test
    fun `a missing hive closes the screen`() {
        hives.hives.value = emptyList()

        val viewModel = detailOf(UUID.randomUUID())

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HT-05 HT-06 HT-07 the detail shows the type, an own type by its current name, deleted type, or none`() {
        val warre = ownType("Warré")
        types.types.value = listOf(warre)
        val zander = hive("V-1", type = HiveType.ZANDER)
        val own = hive("V-2", ownTypeId = warre.meta.id)
        val gone = hive("V-3", ownTypeId = java.util.UUID.randomUUID())
        val none = hive("V-4")
        hives.hives.value = listOf(zander, own, gone, none)
        colonies.colonies.value = emptyList()

        assertEquals(HiveTypeLabel.Predefined(HiveType.ZANDER), detailOf(zander.meta.id).detail.type)
        val ownDetail = detailOf(own.meta.id)
        assertEquals(HiveTypeLabel.Own("Warré"), ownDetail.detail.type)
        types.types.value = listOf(warre.copy(name = "Warré flach"))
        assertEquals(HiveTypeLabel.Own("Warré flach"), ownDetail.detail.type)
        assertEquals(HiveTypeLabel.DeletedOwn, detailOf(gone.meta.id).detail.type)
        assertNull(detailOf(none.meta.id).detail.type)
    }
}
