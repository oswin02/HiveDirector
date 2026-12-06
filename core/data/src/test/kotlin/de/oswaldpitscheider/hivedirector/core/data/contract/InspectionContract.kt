package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [InspectionRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class InspectionContract {
    protected abstract fun repository(): InspectionRepository

    /** A colony that can be inspected. */
    protected abstract suspend fun newColony(): UUID

    private val inspections by lazy { repository() }

    private suspend fun create(colony: UUID, date: LocalDate = TODAY, strength: Int? = null): Inspection =
        (inspections.create(InspectionInput(colony, date, strength = strength)) as WriteResult.Saved).value

    private suspend fun dates(colony: UUID) = inspections.observeOfColony(colony).first().map { it.date }

    @Test
    fun `IN-01 an inspection is saved with only a colony and a date`() = runTest {
        val colony = newColony()

        val inspection = create(colony)

        assertEquals(colony, inspection.colonyId)
        assertEquals(TODAY, inspection.date)
        assertNull(inspection.strength)
        assertEquals(inspection, inspections.observe(inspection.meta.id).first())
    }

    @Test
    fun `IN-03 IN-04 values out of range are rejected and nothing is saved`() = runTest {
        val colony = newColony()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), inspections.create(InspectionInput(colony, TODAY.plusDays(1))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STRENGTH_OUT_OF_RANGE)), inspections.create(InspectionInput(colony, TODAY, strength = 6)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.BROOD_FRAMES_OUT_OF_RANGE)), inspections.create(InspectionInput(colony, TODAY, broodFrames = 31)))
        assertEquals(emptyList<Inspection>(), inspections.observeAll().first())
    }

    @Test
    fun `IN-01 the fields of an inspection are kept`() = runTest {
        val colony = newColony()

        val saved = (
            inspections.create(
                InspectionInput(colony, TODAY, strength = 4, broodFrames = 8, queenSeen = true, foodStores = 3, notes = " Ruhig ", gentleness = 8, calmness = 7),
            ) as WriteResult.Saved
            ).value

        val read = inspections.observe(saved.meta.id).first()!!
        assertEquals(4, read.strength?.value)
        assertEquals(8, read.broodFrames)
        assertEquals(true, read.queenSeen)
        assertEquals(3, read.foodStores?.value)
        assertEquals("Ruhig", read.notes)
        assertEquals(8, read.gentleness?.halves)
        assertEquals(7, read.calmness?.halves)
    }

    @Test
    fun `IN-10 the colony's inspections are listed newest first`() = runTest {
        val colony = newColony()
        val other = newColony()
        create(colony, TODAY.minusDays(20))
        create(colony, TODAY.minusDays(1))
        create(colony, TODAY.minusDays(10))
        create(other, TODAY)

        assertEquals(listOf(TODAY.minusDays(1), TODAY.minusDays(10), TODAY.minusDays(20)), dates(colony))
    }

    @Test
    fun `RM-37 all live inspections of all colonies are read`() = runTest {
        val first = create(newColony(), TODAY.minusDays(5))
        val second = create(newColony(), TODAY.minusDays(2))
        val deleted = create(newColony(), TODAY)
        inspections.delete(deleted.meta.id)

        assertEquals(setOf(first, second), inspections.observeAll().first().toSet())
    }

    @Test
    fun `LO-01 only the latest inspection of each colony is read`() = runTest {
        val linde = newColony()
        val akazie = newColony()
        create(linde, TODAY.minusDays(20))
        val latestLinde = create(linde, TODAY.minusDays(3))
        val onlyAkazie = create(akazie, TODAY.minusDays(9))
        val deleted = create(linde, TODAY)
        inspections.delete(deleted.meta.id)

        assertEquals(setOf(latestLinde, onlyAkazie), inspections.observeLatestPerColony().first().toSet())
    }

    @Test
    fun `IN-11 an update changes the fields and keeps the id`() = runTest {
        val colony = newColony()
        val saved = create(colony, strength = 2)

        val updated = (inspections.update(saved.meta.id, InspectionInput(colony, TODAY.minusDays(1), strength = 5)) as WriteResult.Saved).value

        assertEquals(saved.meta.id, updated.meta.id)
        assertEquals(5, updated.strength?.value)
        assertEquals(TODAY.minusDays(1), updated.date)
        assertEquals(updated, inspections.observe(saved.meta.id).first())
    }

    @Test
    fun `IN-02 an invalid update is rejected and the inspection stays as it was`() = runTest {
        val colony = newColony()
        val saved = create(colony, strength = 2)

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            inspections.update(saved.meta.id, InspectionInput(colony, TODAY.plusDays(1))),
        )
        assertEquals(saved, inspections.observe(saved.meta.id).first())
    }

    @Test
    fun `a deleted inspection is hidden and can no longer be changed`() = runTest {
        val colony = newColony()
        val saved = create(colony)

        assertEquals(WriteResult.Saved(Unit), inspections.delete(saved.meta.id))

        assertNull(inspections.observe(saved.meta.id).first())
        assertEquals(emptyList<LocalDate>(), dates(colony))
        assertEquals(WriteResult.NotFound, inspections.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, inspections.update(saved.meta.id, InspectionInput(colony, TODAY)))
    }
}

class FakeInspectionContractTest : InspectionContract() {
    override fun repository(): InspectionRepository = FakeInspectionRepository()

    // The fake does not check that the colony exists and does not determine the hive (IN-06); both stay in the Room test.
    override suspend fun newColony(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomInspectionContractTest : InspectionContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): InspectionRepository = RoomInspectionRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newColony(): UUID =
        (RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ColonyInput("Linde")) as WriteResult.Saved).value.meta.id
}
