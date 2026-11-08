package de.oswaldpitscheider.hivedirector.feature.hives.migrate

import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class MigrateViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository()
    private val colonies = FakeColonyRepository()
    private val selection = ColonySelection()

    private val forest = apiary("Waldrand")
    private val orchard = apiary("Obstwiese")
    private val meadow = apiary("Wiese")
    private val v1 = hive("V-1", apiaryId = forest.meta.id)
    private val v2 = hive("V-2", apiaryId = forest.meta.id)
    private val v3 = hive("V-3", apiaryId = orchard.meta.id)

    init {
        apiaries.apiaries.value = listOf(forest, orchard, meadow)
        hives.hives.value = listOf(v1, v2, v3)
    }

    private fun migrate(source: MigrateSource, target: java.util.UUID? = null) = MigrateViewModel(source, target, hives, apiaries, colonies, selection, TEST_CLOCK, TEST_ZONE)

    private fun apiaryOf(number: String) = hives.hives.value.orEmpty().single { it.number.value == number }.apiaryId

    @Test
    fun `WA-12 a whole apiary shows how many hives move and offers the other apiaries`() {
        val state = migrate(MigrateSource.Apiary(forest.meta.id)).state.value

        assertFalse(state.loading)
        assertEquals(2, state.hiveCount)
        assertEquals("Waldrand", state.fromName)
        assertEquals(listOf(MigrateTarget.Existing(orchard.meta.id) to "Obstwiese", MigrateTarget.Existing(meadow.meta.id) to "Wiese"), state.targets)
        assertNull(state.target)
        assertEquals(TODAY, state.date)
        assertFalse(state.canSave)
    }

    @Test
    fun `WA-12 migrating an apiary moves all its hives on the date and sums it up`() {
        val viewModel = migrate(MigrateSource.Apiary(forest.meta.id))

        viewModel.selectTarget(MigrateTarget.Existing(orchard.meta.id))
        viewModel.setDate(TODAY.minusDays(3))
        viewModel.save()

        assertEquals(orchard.meta.id, apiaryOf("V-1"))
        assertEquals(orchard.meta.id, apiaryOf("V-2"))
        assertEquals(setOf(TODAY.minusDays(3)), hives.stays.value.filter { it.hiveId in setOf(v1.meta.id, v2.meta.id) && it.to == null }.map { it.from }.toSet())
        assertEquals(MigrateResult(2, "Obstwiese"), viewModel.state.value.result)
    }

    @Test
    fun `WA-12 the selected colonies take their hives along and the selection ends`() {
        val linde = colony("Linde")
        val eiche = colony("Eiche")
        val ahorn = colony("Ahorn")
        colonies.colonies.value = listOf(linde, eiche, ahorn)
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"), placement(eiche, v3, from = "2026-04-01"))
        selection.add(forest.meta.id, listOf(linde.meta.id, eiche.meta.id, ahorn.meta.id))
        val viewModel = migrate(MigrateSource.Colonies(listOf(linde.meta.id, eiche.meta.id, ahorn.meta.id)))

        assertEquals(2, viewModel.state.value.hiveCount)
        viewModel.selectTarget(MigrateTarget.Existing(meadow.meta.id))
        viewModel.save()

        assertEquals(meadow.meta.id, apiaryOf("V-1"))
        assertEquals(forest.meta.id, apiaryOf("V-2"))
        assertEquals(meadow.meta.id, apiaryOf("V-3"))
        assertEquals(MigrateResult(2, "Wiese"), viewModel.state.value.result)
        assertNull(selection.selected.value)
    }

    @Test
    fun `WA-12 a date in the future is rejected at the date field`() {
        val viewModel = migrate(MigrateSource.Apiary(forest.meta.id))

        viewModel.selectTarget(MigrateTarget.Existing(orchard.meta.id))
        viewModel.setDate(TODAY.plusDays(1))
        viewModel.save()

        assertEquals(mapOf(MigrateField.DATE to ValidationError.DATE_IN_FUTURE), viewModel.state.value.errors)
        assertEquals(forest.meta.id, apiaryOf("V-1"))
        assertNull(viewModel.state.value.result)
    }

    @Test
    fun `WA-12 a date before the hives came is rejected and leaves no new apiary behind`() {
        hives.stays.value = listOf(stay(v1, forest, from = "2026-10-29"), stay(v2, forest, from = "2026-10-29"))
        val viewModel = migrate(MigrateSource.Apiary(forest.meta.id))

        viewModel.selectTarget(MigrateTarget.New)
        viewModel.setNewName("Heide")
        viewModel.setDate(TODAY.minusDays(5))
        viewModel.save()

        assertEquals(mapOf(MigrateField.DATE to ValidationError.STAY_OVERLAPS), viewModel.state.value.errors)
        assertEquals(3, apiaries.apiaries.value.orEmpty().size)
        assertEquals(forest.meta.id, apiaryOf("V-2"))
    }

    @Test
    fun `WA-12 the hives can move to a new apiary named on the spot`() {
        val viewModel = migrate(MigrateSource.Apiary(forest.meta.id))

        viewModel.selectTarget(MigrateTarget.New)
        viewModel.setNewName("  Heide ")
        viewModel.save()

        val heath = apiaries.apiaries.value.orEmpty().single { it.name == "Heide" }
        assertEquals(heath.meta.id, apiaryOf("V-1"))
        assertEquals(heath.meta.id, apiaryOf("V-2"))
        assertEquals(MigrateResult(2, "Heide"), viewModel.state.value.result)
    }

    @Test
    fun `WA-12 a new apiary needs a name`() {
        val viewModel = migrate(MigrateSource.Apiary(forest.meta.id))

        viewModel.selectTarget(MigrateTarget.New)
        viewModel.save()

        assertEquals(mapOf(MigrateField.NAME to ValidationError.NAME_MISSING), viewModel.state.value.errors)
        assertEquals(forest.meta.id, apiaryOf("V-1"))
    }

    @Test
    fun `WA-13 a single hive migrates and is not offered its own apiary`() {
        val viewModel = migrate(MigrateSource.Hives(listOf(v3.meta.id)))

        assertEquals(1, viewModel.state.value.hiveCount)
        assertEquals(listOf("Waldrand", "Wiese"), viewModel.state.value.targets.map { it.second })
        viewModel.selectTarget(MigrateTarget.Existing(forest.meta.id))
        viewModel.save()

        assertEquals(forest.meta.id, apiaryOf("V-3"))
        assertEquals(MigrateResult(1, "Waldrand"), viewModel.state.value.result)
    }

    @Test
    fun `WA-15 hives that came together from one apiary are offered back there first`() {
        hives.stays.value = listOf(
            stay(v1, orchard, from = "2026-04-01", to = "2026-07-10"),
            stay(v1, forest, from = "2026-07-10"),
            stay(v2, orchard, from = "2026-05-01", to = "2026-07-10"),
            stay(v2, forest, from = "2026-07-10"),
        )

        val state = migrate(MigrateSource.Apiary(forest.meta.id)).state.value

        assertEquals(orchard.meta.id, state.backTo)
        assertEquals(MigrateTarget.Existing(orchard.meta.id), state.targets.first().first)
        assertEquals(MigrateTarget.Existing(orchard.meta.id), state.target)
        assertTrue(state.canSave)
    }

    @Test
    fun `WA-15 hives that came on different days are not offered a way back`() {
        hives.stays.value = listOf(
            stay(v1, orchard, from = "2026-04-01", to = "2026-07-10"),
            stay(v1, forest, from = "2026-07-10"),
            stay(v2, orchard, from = "2026-05-01", to = "2026-07-11"),
            stay(v2, forest, from = "2026-07-11"),
        )

        val state = migrate(MigrateSource.Apiary(forest.meta.id)).state.value

        assertNull(state.backTo)
        assertNull(state.target)
    }

    @Test
    fun `an apiary without hives has nothing to migrate`() {
        val state = migrate(MigrateSource.Apiary(meadow.meta.id)).state.value

        assertEquals(0, state.hiveCount)
        assertFalse(state.canSave)
    }

    @Test
    fun `WA-20 hives scanned from several apiaries open the migration with this apiary as target and the date of today`() {
        hives.stays.value = listOf(stay(v1, orchard, from = "2026-04-01", to = "2026-07-10"), stay(v1, forest, from = "2026-07-10"))

        val viewModel = migrate(MigrateSource.Hives(listOf(v1.meta.id, v3.meta.id)), target = meadow.meta.id)
        val state = viewModel.state.value

        assertEquals(2, state.hiveCount)
        assertEquals(MigrateTarget.Existing(meadow.meta.id), state.target)
        assertEquals(TODAY, state.date)
        assertEquals(forest.meta.id, apiaryOf("V-1"))

        viewModel.save()

        assertEquals(listOf(meadow.meta.id, meadow.meta.id), listOf(apiaryOf("V-1"), apiaryOf("V-3")))
    }
}
