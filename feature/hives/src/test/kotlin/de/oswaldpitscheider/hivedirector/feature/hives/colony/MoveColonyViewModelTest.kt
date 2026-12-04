package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class MoveColonyViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()

    private val v1 = hive("V-1")
    private val v2 = hive("V-2", name = "Big blue")
    private val linde = colony("Linde")

    init {
        hives.hives.value = listOf(v1, v2)
        colonies.colonies.value = listOf(linde)
    }

    private val picked = PickedHive()
    private val rearing = FakeRearingRepository()
    private val view = FakeViewMode()
    private val inRearing = HivesInRearing(rearing, FakeTaskRepository(), view, TEST_CLOCK, TEST_ZONE)

    private fun moveOf(id: UUID) = MoveColonyViewModel(
        id = id,
        colonies = colonies,
        hives = hives,
        picked = picked,
        inRearing = inRearing,
        clock = TEST_CLOCK,
        zones = TEST_ZONE,
    )

    @Test
    fun `HM-40 a hive picked by scanning is chosen as the target`() {
        placed()
        val viewModel = moveOf(linde.meta.id)

        picked.pick(v2.meta.id)

        assertEquals(v2.meta.id, viewModel.state.value.hiveId)
        assertNull(picked.hive.value)
    }

    private fun placed(from: String = "2026-04-01") {
        colonies.placements.value = listOf(placement(linde, v1, from = from))
    }

    @Test
    fun `the screen shows the colony, its hive, the free hives and today as date`() {
        val retired = hive("V-3", status = HiveStatus.RETIRED)
        hives.hives.value = listOf(v1, v2, retired)
        placed()

        val state = moveOf(linde.meta.id).state.value

        assertEquals("Linde", state.colonyName)
        assertEquals("V-1", state.currentHiveName)
        assertEquals(listOf(HiveOption(v2.meta.id, "Big blue")), state.freeHives)
        assertEquals(TODAY, state.date)
        assertFalse(state.canSave)
    }

    @Test
    fun `HM-30 moving closes the old placement and opens the new one on the chosen date`() {
        placed()
        val viewModel = moveOf(linde.meta.id)

        viewModel.selectHive(v2.meta.id)
        viewModel.setDate(LocalDate.parse("2026-06-15"))
        viewModel.save()

        val (old, new) = colonies.placements.value
        assertEquals(LocalDate.parse("2026-06-15"), old.to)
        assertEquals(v2.meta.id, new.hiveId)
        assertEquals(LocalDate.parse("2026-06-15"), new.from)
        assertNull(new.to)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-32 a colony without a hive is placed instead of moved`() {
        val viewModel = moveOf(linde.meta.id)
        assertNull(viewModel.state.value.currentHiveName)

        viewModel.selectHive(v1.meta.id)
        viewModel.save()

        val placement = colonies.placements.value.single()
        assertEquals(v1.meta.id, placement.hiveId)
        assertEquals(TODAY, placement.from)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-36 a date in the future is rejected at the date field`() {
        placed()
        val viewModel = moveOf(linde.meta.id)

        viewModel.selectHive(v2.meta.id)
        viewModel.setDate(TODAY.plusDays(1))
        viewModel.save()

        assertEquals(mapOf(MoveField.DATE to ValidationError.DATE_IN_FUTURE), viewModel.state.value.errors)
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `HM-36 a date before the colony moved into its current hive is rejected at the date field`() {
        placed(from = "2026-04-01")
        val viewModel = moveOf(linde.meta.id)

        viewModel.selectHive(v2.meta.id)
        viewModel.setDate(LocalDate.parse("2026-03-01"))
        viewModel.save()

        assertEquals(mapOf(MoveField.DATE to ValidationError.END_BEFORE_START), viewModel.state.value.errors)
    }

    @Test
    fun `HM-38 a date on which the target hive held another colony is rejected at the date field`() {
        val akazie = colony("Akazie")
        colonies.colonies.value = listOf(linde, akazie)
        colonies.placements.value = listOf(placement(akazie, v2, from = "2026-04-01", to = "2026-07-01"))
        val viewModel = moveOf(linde.meta.id)

        viewModel.selectHive(v2.meta.id)
        viewModel.setDate(LocalDate.parse("2026-06-01"))
        viewModel.save()

        assertEquals(mapOf(MoveField.DATE to ValidationError.PLACEMENT_OVERLAPS), viewModel.state.value.errors)
        assertEquals(1, colonies.placements.value.size)
    }

    @Test
    fun `HM-31 a hive that was taken in the meantime is rejected at the hive field`() {
        placed()
        val viewModel = moveOf(linde.meta.id)
        viewModel.selectHive(v2.meta.id)
        colonies.retiredHives += v2.meta.id

        viewModel.save()

        assertEquals(mapOf(MoveField.HIVE to ValidationError.HIVE_RETIRED), viewModel.state.value.errors)
    }

    @Test
    fun `HM-37 a colony that is not active cannot be placed, so the screen closes`() {
        colonies.colonies.value = listOf(linde.copy(status = ColonyStatus.SOLD))

        assertTrue(moveOf(linde.meta.id).state.value.closed)
    }

    @Test
    fun `a missing colony closes the screen`() {
        assertTrue(moveOf(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `RS-33 a mating nuc of a running series says so where a colony is moved`() {
        val box = hive("BK-1", type = HiveType.MATING_NUC)
        hives.hives.value = listOf(box)
        val series = RearingSeries(testMeta(), "2026-1", TODAY)
        rearing.series.value = listOf(series)
        rearing.cells.value = listOf(RearingCell(testMeta(), series.meta.id, hiveId = box.meta.id))

        assertEquals(listOf("2026-1"), moveOf(linde.meta.id).state.value.freeHives.map { it.matingNucOf })
    }
}
