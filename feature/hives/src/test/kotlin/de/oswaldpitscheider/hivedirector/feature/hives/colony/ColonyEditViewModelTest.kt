package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.PickedHive
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ColonyEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }

    private val picked = PickedHive()

    private fun newColony(inHive: UUID? = null) =
        ColonyEditViewModel(id = null, hiveId = inHive, colonies = colonies, hives = hives, picked = picked, clock = TEST_CLOCK, zones = TEST_ZONE)

    private fun edit(id: UUID) =
        ColonyEditViewModel(id = id, hiveId = null, colonies = colonies, hives = hives, picked = picked, clock = TEST_CLOCK, zones = TEST_ZONE)

    @Test
    fun `HM-39 a new colony from an empty hive has this hive already chosen`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)

        val viewModel = newColony(inHive = v1.meta.id)
        viewModel.save()

        assertEquals(v1.meta.id, colonies.placements.value.single().hiveId)
    }

    @Test
    fun `HM-40 a hive picked by scanning is chosen and the pick is taken`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val viewModel = newColony()

        picked.pick(v1.meta.id)

        assertEquals(v1.meta.id, viewModel.state.value.form.hiveId)
        assertNull(picked.hive.value)
    }

    @Test
    fun `HM-40 an old pick is not taken by a picker opened later`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        picked.pick(v1.meta.id)

        val viewModel = newColony()

        assertNull(viewModel.state.value.form.hiveId)
    }

    private val saved get() = colonies.colonies.value

    @Test
    fun `HM-20 a new colony with a name only is saved as active and opened`() {
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde"))
        viewModel.save()

        val colony = saved.single()
        assertEquals("Linde", colony.name)
        assertEquals(ColonyStatus.ACTIVE, colony.status)
        assertEquals(colony.meta.id, viewModel.state.value.createdId)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `LO-08 HM-20 a colony without a name is saved`() {
        val viewModel = newColony()

        viewModel.save()

        assertEquals(emptyMap<ColonyField, ValidationError>(), viewModel.state.value.errors)
        assertEquals(1, saved.size)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-21 a new colony can be placed in a hive right away`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde", hiveId = v1.meta.id))
        viewModel.save()

        val placement = colonies.placements.value.single()
        assertEquals(saved.single().meta.id, placement.colonyId)
        assertEquals(v1.meta.id, placement.hiveId)
        assertEquals(TODAY, placement.from)
    }

    @Test
    fun `HM-21 only active hives without a colony are offered`() {
        val free = hive("V-1", name = "Big blue")
        val occupied = hive("V-2")
        val retired = hive("V-3", status = HiveStatus.RETIRED)
        hives.hives.value = listOf(free, occupied, retired)
        val akazie = colony("Akazie")
        colonies.colonies.value = listOf(akazie)
        colonies.placements.value = listOf(placement(akazie, occupied, from = "2026-04-01"))

        val viewModel = newColony()

        assertEquals(listOf(HiveOption(free.meta.id, "Big blue")), viewModel.state.value.freeHives)
    }

    @Test
    fun `HM-22 an inspection interval outside 1 to 60 days is rejected at its field`() {
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde", inspectionIntervalDays = "61"))
        viewModel.save()

        assertEquals(mapOf(ColonyField.INTERVAL to ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE), viewModel.state.value.errors)
        assertTrue(saved.isEmpty())
    }

    @Test
    fun `HM-22 an inspection interval that is not a whole number is rejected at its field`() {
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde", inspectionIntervalDays = "1,5"))
        viewModel.save()

        assertEquals(mapOf(ColonyField.INTERVAL to ValidationError.NUMBER_INVALID_FORMAT), viewModel.state.value.errors)
    }

    @Test
    fun `HM-26 a queen year after the current year is rejected at its field`() {
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde", queenYear = 2027))
        viewModel.save()

        assertEquals(mapOf(ColonyField.QUEEN_YEAR to ValidationError.QUEEN_YEAR_OUT_OF_RANGE), viewModel.state.value.errors)
    }

    @Test
    fun `HM-26 a queen year before 2000 is rejected at its field`() {
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde", queenYear = 1999))
        viewModel.save()

        assertEquals(mapOf(ColonyField.QUEEN_YEAR to ValidationError.QUEEN_YEAR_OUT_OF_RANGE), viewModel.state.value.errors)
    }

    @Test
    fun `HM-26 the queen year is picked from the current year back to six years ago, newest first`() {
        // Today is 31 October 2026.
        val years = newColony().state.value.queenYears

        assertEquals((2026 downTo 2020).toList(), years.map { it.year })
    }

    @Test
    fun `HM-26 an older queen year already stored stays in the list`() {
        val alt = colony("Alt", queenYear = 2015)
        colonies.colonies.value = listOf(alt)

        val years = edit(alt.meta.id).state.value.queenYears

        assertEquals((2026 downTo 2020).toList() + 2015, years.map { it.year })
    }

    @Test
    fun `HM-23 every offered queen year shows its marking colour`() {
        val years = newColony().state.value.queenYears.associate { it.year to it.colour }

        assertEquals(QueenColour.BLUE, years[2025])
        assertEquals(QueenColour.WHITE, years[2026])
        assertEquals(QueenColour.GREEN, years[2024])
    }

    @Test
    fun `HM-26 a picked queen year is saved`() {
        val viewModel = newColony()

        viewModel.update(ColonyForm(name = "Linde", queenYear = 2024))
        viewModel.save()

        assertEquals(2024, saved.single().queenYear)
    }

    @Test
    fun `an existing colony is shown in the form and can be changed`() {
        val linde = colony("Linde", queenYear = 2025).copy(origin = ColonyOrigin.SWARM, inspectionIntervalDays = 9)
        colonies.colonies.value = listOf(linde)
        val viewModel = edit(linde.meta.id)

        assertEquals(
            ColonyForm(name = "Linde", origin = ColonyOrigin.SWARM, queenYear = 2025, inspectionIntervalDays = "9"),
            viewModel.state.value.form,
        )
        viewModel.update(viewModel.state.value.form.copy(name = "Linde Nord", queenMarked = true))
        viewModel.save()

        assertEquals("Linde Nord", saved.single().name)
        assertEquals(true, saved.single().queenMarked)
        assertNull(viewModel.state.value.createdId)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `HM-24 leaving ACTIVE says that the colony moves out and closes its placement`() {
        val v1 = hive("V-1")
        hives.hives.value = listOf(v1)
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        val viewModel = edit(linde.meta.id)
        assertFalse(viewModel.state.value.leavesHive)

        viewModel.update(viewModel.state.value.form.copy(status = ColonyStatus.DEAD))
        assertTrue(viewModel.state.value.leavesHive)
        viewModel.save()

        assertEquals(TODAY, colonies.placements.value.single().to)
    }

    @Test
    fun `a missing colony closes the screen`() {
        assertTrue(edit(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `HM-25 and LF-13 a colony is deleted from its edit form after confirmation, and the form closes`() {
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        val viewModel = edit(linde.meta.id)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertEquals(listOf(linde.meta.id), colonies.deleted)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `LF-13 a cancelled deletion keeps the colony`() {
        val linde = colony("Linde")
        colonies.colonies.value = listOf(linde)
        val viewModel = edit(linde.meta.id)

        viewModel.requestDelete()
        viewModel.dismissDelete()

        assertFalse(viewModel.state.value.confirmingDelete)
        assertTrue(colonies.deleted.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }
}
