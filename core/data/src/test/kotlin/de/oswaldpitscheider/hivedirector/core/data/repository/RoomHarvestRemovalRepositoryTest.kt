package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHarvestRemovalRepositoryTest : DatabaseTest() {

    private val removals by lazy { RoomHarvestRemovalRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val day = LocalDate.of(2026, 6, 15)

    private suspend fun colony(name: String = "Linde"): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value

    private suspend fun record(colony: Colony, combs: String, date: LocalDate = day, weight: Grams? = Grams(2_000)): HarvestRemoval =
        (removals.create(HarvestRemovalInput(colony.meta.id, date, combs), weight) as WriteResult.Saved).value

    @Test
    fun `HV-13 a removal is saved with version 1 and its estimate, newest first`() = runTest {
        val linde = colony()
        record(linde, "3", day.minusDays(2))
        val newest = record(linde, "6")

        assertEquals(listOf(Grams(12_000), 1, false), listOf(newest.amount, newest.meta.version, newest.amountEntered))
        assertEquals(listOf(6, 3), removals.observeAll().first().map { it.combs })
        assertEquals(listOf(6, 3), removals.observeOfColony(linde.meta.id).first().map { it.combs })
    }

    @Test
    fun `HV-12 the removals of a colony are listed apart from those of another`() = runTest {
        val linde = colony()
        val akazie = colony("Akazie")
        record(linde, "3")
        record(akazie, "5")

        assertEquals(listOf(5), removals.observeOfColony(akazie.meta.id).first().map { it.combs })
    }

    @Test
    fun `HV-13 invalid values and an unknown colony are rejected and nothing is saved`() = runTest {
        val linde = colony()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.REMOVAL_AMOUNT_MISSING)), removals.create(HarvestRemovalInput(linde.meta.id, day), null))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), removals.create(HarvestRemovalInput(linde.meta.id, day.plusDays(400), "3"), null))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), removals.create(HarvestRemovalInput(UUID.randomUUID(), day, "3"), null))
        assertEquals(emptyList<HarvestRemoval>(), removals.observeAll().first())
    }

    @Test
    fun `HV-19 editing recalculates the estimate and keeps the extraction, deleting leaves a tombstone`() = runTest {
        val linde = colony()
        val first = record(linde, "3")
        later()

        val edited = (removals.update(first.meta.id, HarvestRemovalInput(linde.meta.id, day, "4", honeyType = "Raps"), Grams(2_500)) as WriteResult.Saved).value

        assertEquals(listOf(4, Grams(10_000), "Raps", 2), listOf(edited.combs, edited.amount, edited.honeyType, edited.meta.version))
        assertEquals(WriteResult.Saved(Unit), removals.delete(first.meta.id))
        assertEquals(emptyList<HarvestRemoval>(), removals.observeAll().first())
        assertEquals(WriteResult.NotFound, removals.delete(first.meta.id))
        assertEquals(WriteResult.NotFound, removals.update(first.meta.id, HarvestRemovalInput(linde.meta.id, day, "4"), null))
    }

    @Test
    fun `HV-24 the removals of a deleted colony stay`() = runTest {
        val linde = colony()
        record(linde, "3")

        colonies.delete(linde.meta.id)

        assertEquals(1, removals.observeAll().first().size)
    }
}
