package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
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
class RoomInspectionRepositoryTest : DatabaseTest() {

    private val inspections by lazy { RoomInspectionRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private val today = LocalDate.of(2026, 6, 15)
    private val may1 = LocalDate.of(2026, 5, 1)
    private val june1 = LocalDate.of(2026, 6, 1)

    private suspend fun hive(number: String): Hive = (hives.create(HiveInput(number)) as WriteResult.Saved).value

    private suspend fun colony(placing: Placing? = null): Colony =
        (colonies.create(ColonyInput("Linde"), placing) as WriteResult.Saved).value

    private suspend fun create(colony: Colony, date: LocalDate, strength: Int? = null): Inspection =
        (inspections.create(InspectionInput(colony.meta.id, date, strength = strength)) as WriteResult.Saved).value

    @Test
    fun `IN-01 an inspection is saved with only a colony and a date`() = runTest {
        val colony = colony()

        val inspection = create(colony, today)

        assertEquals(1, inspection.meta.version)
        assertEquals(inspection, inspections.observe(inspection.meta.id).first())
    }

    @Test
    fun `RM-37 all live inspections of all colonies are read for the due overview`() = runTest {
        val linde = colony()
        val akazie = colony()
        val first = create(linde, may1)
        val second = create(akazie, june1)
        val deleted = create(akazie, today)
        inspections.delete(deleted.meta.id)

        assertEquals(setOf(first.meta.id, second.meta.id), inspections.observeAll().first().map { it.meta.id }.toSet())
    }

    @Test
    fun `invalid input is rejected`() = runTest {
        val colony = colony()

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            inspections.create(InspectionInput(colony.meta.id, today.plusDays(1))),
        )
    }

    @Test
    fun `an inspection of an unknown or deleted colony is rejected`() = runTest {
        val deleted = colony()
        colonies.delete(deleted.meta.id)
        val rejected = WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))

        assertEquals(rejected, inspections.create(InspectionInput(deleted.meta.id, today)))
        assertEquals(rejected, inspections.create(InspectionInput(UUID.randomUUID(), today)))
    }

    @Test
    fun `IN-06 the hive is the hive of the colony's placement on the inspection date`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val colony = colony(Placing(h1.meta.id, may1))
        colonies.move(colony.meta.id, h2.meta.id, june1)

        assertNull(create(colony, LocalDate.of(2026, 4, 30)).hiveId)
        assertEquals(h1.meta.id, create(colony, LocalDate.of(2026, 5, 31)).hiveId)
        assertEquals(h2.meta.id, create(colony, june1).hiveId) // on a move day the new placement applies
        assertEquals(h2.meta.id, create(colony, today).hiveId)
    }

    @Test
    fun `IN-06 changing the date determines the hive again, a later move does not change it`() = runTest {
        val h1 = hive("V-1")
        val h2 = hive("V-2")
        val colony = colony(Placing(h1.meta.id, may1))
        val inspection = create(colony, LocalDate.of(2026, 5, 10))
        colonies.move(colony.meta.id, h2.meta.id, june1)

        assertEquals(h1.meta.id, inspections.observe(inspection.meta.id).first()!!.hiveId)

        val changed = inspections.update(inspection.meta.id, InspectionInput(colony.meta.id, today))

        assertEquals(h2.meta.id, (changed as WriteResult.Saved).value.hiveId)
    }

    @Test
    fun `IN-11 editing an inspection increases its version and sets time and device`() = runTest {
        val colony = colony()
        val inspection = create(colony, today)
        setSyncedVersion("inspection", inspection.meta.id, 1)
        later()

        val edited = (inspections.update(inspection.meta.id, InspectionInput(colony.meta.id, today, strength = 4)) as WriteResult.Saved).value

        assertEquals(2, edited.meta.version)
        assertEquals(now, edited.meta.updatedAt)
        assertEquals(device, edited.meta.updatedBy)
        assertEquals(Scale1to5(4), edited.strength)
        assertEquals("1", column("inspection", inspection.meta.id, "syncedVersion"))
    }

    @Test
    fun `IN-10 the colony's inspections are listed newest first`() = runTest {
        val colony = colony()
        val other = colony()
        create(colony, may1)
        create(colony, today)
        create(colony, june1)
        create(other, today)

        assertEquals(listOf(today, june1, may1), inspections.observeOfColony(colony.meta.id).first().map { it.date })
    }

    @Test
    fun `a deleted inspection is hidden and can no longer be changed`() = runTest {
        val colony = colony()
        val inspection = create(colony, today)

        assertEquals(WriteResult.Saved(Unit), inspections.delete(inspection.meta.id))

        assertNull(inspections.observe(inspection.meta.id).first())
        assertEquals(emptyList<Inspection>(), inspections.observeOfColony(colony.meta.id).first())
        assertEquals("2", column("inspection", inspection.meta.id, "version"))
        assertEquals(WriteResult.NotFound, inspections.update(inspection.meta.id, InspectionInput(colony.meta.id, today)))
        assertEquals(WriteResult.NotFound, inspections.delete(inspection.meta.id))
    }

    @Test
    fun `BT-01 the breeding traits are saved as half points and read back`() = runTest {
        val colony = colony()

        val saved = (inspections.create(InspectionInput(colony.meta.id, today, gentleness = 7, calmness = 8, swarmTendency = 5)) as WriteResult.Saved).value

        val read = inspections.observe(saved.meta.id).first()
        assertEquals(saved, read)
        assertEquals(listOf(7, 8, 5), listOf(read?.gentleness?.halves, read?.calmness?.halves, read?.swarmTendency?.halves))
    }

    @Test
    fun `IN-14 the combs given and taken are saved and read back`() = runTest {
        val colony = colony()
        val changes = CombChanges(combs = 1, foundation = 2, broodCombs = -1, foodCombs = -30)

        val saved = (inspections.create(InspectionInput(colony.meta.id, today, combChanges = changes)) as WriteResult.Saved).value

        val read = inspections.observe(saved.meta.id).first()
        assertEquals(saved, read)
        assertEquals(changes, read?.combChanges)
    }
}
