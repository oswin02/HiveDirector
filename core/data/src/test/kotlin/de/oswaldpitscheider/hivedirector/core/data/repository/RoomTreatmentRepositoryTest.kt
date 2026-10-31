package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomTreatmentRepositoryTest : DatabaseTest() {

    private val treatments by lazy { RoomTreatmentRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val today = LocalDate.of(2026, 6, 15)

    private suspend fun colony(): Colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value

    private fun input(colony: Colony, date: LocalDate = today, days: Int? = 7) =
        TreatmentInput(colony.meta.id, date, product = "Oxalsäure", withdrawalDays = days)

    private suspend fun create(colony: Colony, date: LocalDate = today): Treatment =
        (treatments.create(input(colony, date)) as WriteResult.Saved).value

    @Test
    fun `RM-10 a treatment is saved and read back`() = runTest {
        val treatment = create(colony())

        assertEquals(1, treatment.meta.version)
        assertEquals(treatment, treatments.observe(treatment.meta.id).first())
    }

    @Test
    fun `RM-11 invalid input is rejected`() = runTest {
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.WITHDRAWAL_DAYS_MISSING)),
            treatments.create(input(colony(), days = null)),
        )
    }

    @Test
    fun `a treatment of an unknown or deleted colony is rejected`() = runTest {
        val deleted = colony()
        colonies.delete(deleted.meta.id)
        val rejected = WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))

        assertEquals(rejected, treatments.create(input(deleted)))
        assertEquals(rejected, treatments.create(TreatmentInput(UUID.randomUUID(), today, product = "X", withdrawalDays = 0)))
    }

    @Test
    fun `an update increases the version and keeps the synced version`() = runTest {
        val colony = colony()
        val treatment = create(colony)
        setSyncedVersion("treatment", treatment.meta.id, 1)
        later()

        val updated = (treatments.update(treatment.meta.id, input(colony, days = 14)) as WriteResult.Saved).value

        assertEquals(2, updated.meta.version)
        assertEquals(now, updated.meta.updatedAt)
        assertEquals(14, updated.withdrawalDays)
        assertEquals("1", column("treatment", treatment.meta.id, "syncedVersion"))
    }

    @Test
    fun `treatments are listed newest first per colony, and all live treatments together`() = runTest {
        val colony = colony()
        val other = colony()
        create(colony, today.minusDays(30))
        create(colony, today)
        val gone = create(other, today.minusDays(5))
        treatments.delete(gone.meta.id)
        create(other, today.minusDays(1))

        assertEquals(listOf(today, today.minusDays(30)), treatments.observeOfColony(colony.meta.id).first().map { it.date })
        assertEquals(3, treatments.observeAll().first().size)
    }

    @Test
    fun `a deleted treatment is hidden and can no longer be changed`() = runTest {
        val colony = colony()
        val treatment = create(colony)

        assertEquals(WriteResult.Saved(Unit), treatments.delete(treatment.meta.id))

        assertNull(treatments.observe(treatment.meta.id).first())
        assertEquals(WriteResult.NotFound, treatments.update(treatment.meta.id, input(colony)))
        assertEquals(WriteResult.NotFound, treatments.delete(treatment.meta.id))
    }
}
