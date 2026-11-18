package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class ColonyDetailViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }

    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private val queens = FakeQueenRepository()

    private fun detailOf(id: UUID) = ColonyDetailViewModel(id, colonies, hives, apiaries, queens)

    private val ColonyDetailViewModel.detail get() = (state.value.content as ScreenState.Content).value

    @Test
    fun `HM-41 the detail shows the latest three placements and says when there are more`() {
        val linde = colony("Linde")
        val hiveList = (1..4).map { hive("V-$it") }
        hives.hives.value = hiveList
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(
            placement(linde, hiveList[0], "2023-04-01", to = "2024-04-01"),
            placement(linde, hiveList[1], "2024-04-01", to = "2025-04-01"),
            placement(linde, hiveList[2], "2025-04-01", to = "2026-04-01"),
            placement(linde, hiveList[3], "2026-04-01"),
        )

        val detail = detailOf(linde.meta.id).detail

        assertEquals(listOf("V-4", "V-3", "V-2"), detail.history.map { it.hiveName })
        assertTrue(detail.morePlacements)
    }

    @Test
    fun `HM-33 the colony shows its current hive and its placement history, newest first`() {
        val v1 = hive("V-1")
        val v2 = hive("V-2", name = "Big blue")
        hives.hives.value = listOf(v1, v2)
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(
            placement(linde, v1, from = "2026-04-01", to = "2026-06-15"),
            placement(linde, v2, from = "2026-06-15"),
        )

        val detail = detailOf(linde.meta.id).detail

        assertEquals(v2.meta.id, detail.hiveId)
        assertEquals("Big blue", detail.hiveName)
        assertEquals(
            listOf(
                ColonyPlacementRow(v2.meta.id, "Big blue", LocalDate.parse("2026-06-15"), null),
                ColonyPlacementRow(v1.meta.id, "V-1", LocalDate.parse("2026-04-01"), LocalDate.parse("2026-06-15")),
            ),
            detail.history,
        )
    }

    @Test
    fun `LF-08 the header names the apiary of the current hive`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val v2 = hive("V-2", name = "Big blue", apiaryId = orchard.meta.id)
        hives.hives.value = listOf(v2)
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, v2, from = "2026-06-15"))

        assertEquals("Obstwiese", detailOf(linde.meta.id).detail.apiaryName)
    }

    @Test
    fun `HM-33 a colony without an open placement has no current hive`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val linde = colony("Linde", status = ColonyStatus.SOLD)
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01", to = "2026-06-15"))

        val detail = detailOf(linde.meta.id).detail

        assertNull(detail.hiveId)
        assertEquals(ColonyStatus.SOLD, detail.status)
    }

    @Test
    fun `HM-18 a placement in a deleted hive has no hive name, so it shows as deleted hive`() {
        val gone = hive("V-9")
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, gone, from = "2026-04-01", to = "2026-06-15"))

        val row = detailOf(linde.meta.id).detail.history.single()

        assertEquals(gone.meta.id, row.hiveId)
        assertNull(row.hiveName)
    }

    @Test
    fun `QN-16 HM-23 the header shows the badge of the colony's current queen`() {
        val linde = colony("Linde")
        val old = queen(2022)
        val current = queen(2025)
        colonies.colonies.value = listOf(linde)
        queens.queens.value = listOf(old, current)
        queens.assignments.value = listOf(queenAssignment(old, linde, "2023-04-01", "2025-06-01"), queenAssignment(current, linde, "2025-06-01"))

        assertEquals(2025, detailOf(linde.meta.id).detail.queenYear)
    }

    @Test
    fun `QN-16 HM-23 without a current queen, or with one without a year, no badge is shown`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val gone = queen(2024)
        val numbered = queen(year = null, number = "BZ 7")
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(gone, numbered)
        queens.assignments.value = listOf(queenAssignment(gone, linde, "2024-04-01", "2026-06-01"), queenAssignment(numbered, bach, "2026-04-01"))

        assertNull(detailOf(linde.meta.id).detail.queenYear)
        assertNull(detailOf(bach.meta.id).detail.queenYear)
    }

    @Test
    fun `a missing colony closes the screen`() {
        assertTrue(detailOf(UUID.randomUUID()).state.value.closed)
    }
}
