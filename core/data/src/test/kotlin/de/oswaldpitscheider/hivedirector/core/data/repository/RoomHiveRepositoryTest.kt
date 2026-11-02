package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHiveRepositoryTest : DatabaseTest() {

    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) }
    private val colony by lazy { insertColony() }
    private val day = LocalDate.of(2026, 5, 1)

    private suspend fun create(number: String): Hive = (hives.create(HiveInput(number)) as WriteResult.Saved).value

    private val taken = WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_TAKEN))
    private val occupied = WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))

    @Test
    fun `a new hive is saved with version 1 and listed by number ignoring case`() = runTest {
        val hive = create("b-2")
        create("A-1")
        create("C-3")

        assertEquals(1, hive.meta.version)
        assertEquals(HiveStatus.ACTIVE, hive.status)
        assertEquals(listOf("A-1", "b-2", "C-3"), hives.observeAll().first().map { it.number.value })
    }

    @Test
    fun `invalid input is rejected with the validation errors`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_CONTAINS_PIPE)), hives.create(HiveInput("A|1")))
    }

    @Test
    fun `an update increases the version and keeps the synced version`() = runTest {
        val hive = create("V-1")
        setSyncedVersion("hive", hive.meta.id, 1)
        later()

        val updated = (hives.update(hive.meta.id, HiveInput("V-1", name = "Linde")) as WriteResult.Saved).value

        assertEquals(2, updated.meta.version)
        assertEquals(now, updated.meta.updatedAt)
        assertEquals("Linde", updated.name)
        assertEquals("1", column("hive", hive.meta.id, "syncedVersion"))
    }

    @Test
    fun `QR-25 a hive scanned from a label printed in advance keeps the UUID of the label`() = runTest {
        val labelId = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")

        val hive = (hives.create(HiveInput("V-007", name = "Neu"), id = labelId) as WriteResult.Saved).value

        assertEquals(labelId, hive.meta.id)
        assertEquals(hive, hives.observe(labelId).first())
    }

    @Test
    fun `QR-25 a hive is not created twice with the same UUID, and its number must be free`() = runTest {
        val labelId = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")
        hives.create(HiveInput("V-007"), id = labelId)
        create("V-008")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_EXISTS)), hives.create(HiveInput("V-009"), id = labelId))
        assertEquals(taken, hives.create(HiveInput("v-008"), id = UUID.randomUUID()))
    }

    @Test
    fun `QR-24 a deleted hive is recognised by its UUID`() = runTest {
        val hive = create("V-1")
        val live = create("V-2")
        hives.delete(hive.meta.id)

        assertTrue(hives.isDeleted(hive.meta.id))
        assertFalse(hives.isDeleted(live.meta.id))
        assertFalse(hives.isDeleted(UUID.randomUUID()))
    }

    @Test
    fun `HM-12 a number used by another live hive is rejected, ignoring case`() = runTest {
        create("V-2026-014")
        create("Ä-1")

        assertEquals(taken, hives.create(HiveInput("v-2026-014")))
        assertEquals(taken, hives.create(HiveInput(" V-2026-014 ")))
        assertEquals(taken, hives.create(HiveInput("ä-1")))
        assertEquals(2, hives.observeAll().first().size)
    }

    @Test
    fun `HM-12 renaming to the number of another hive is rejected, keeping its own number is not`() = runTest {
        create("V-1")
        val hive = create("V-2")

        assertEquals(taken, hives.update(hive.meta.id, HiveInput("v-1")))
        assertTrue(hives.update(hive.meta.id, HiveInput("v-2")) is WriteResult.Saved)
    }

    @Test
    fun `HM-12 the number of a deleted hive can be used again`() = runTest {
        val old = create("V-1")
        hives.delete(old.meta.id)

        assertTrue(hives.create(HiveInput("V-1")) is WriteResult.Saved)
    }

    @Test
    fun `HM-16 a hive with an open placement cannot be retired`() = runTest {
        val hive = create("V-1")
        insertPlacement(colony, hive.meta.id, day)

        assertEquals(occupied, hives.update(hive.meta.id, HiveInput("V-1", status = HiveStatus.RETIRED)))
        assertEquals(HiveStatus.ACTIVE, hives.observe(hive.meta.id).first()!!.status)
        assertTrue(hives.update(hive.meta.id, HiveInput("V-1", name = "Linde")) is WriteResult.Saved)
    }

    @Test
    fun `HM-16 a hive with an open placement cannot be deleted`() = runTest {
        val hive = create("V-1")
        insertPlacement(colony, hive.meta.id, day)

        assertEquals(occupied, hives.delete(hive.meta.id))
        assertEquals(hive, hives.observe(hive.meta.id).first())
    }

    @Test
    fun `HM-16 closed and deleted placements do not block retiring or deleting`() = runTest {
        val hive = create("V-1")
        insertPlacement(colony, hive.meta.id, day, to = day.plusDays(10))
        insertPlacement(colony, hive.meta.id, day.plusDays(10), deleted = true)

        assertTrue(hives.update(hive.meta.id, HiveInput("V-1", status = HiveStatus.RETIRED)) is WriteResult.Saved)
        assertEquals(WriteResult.Saved(Unit), hives.delete(hive.meta.id))
    }

    @Test
    fun `HM-18 deleting a hive keeps its closed placements and the inspections that reference it`() = runTest {
        val hive = create("V-1")
        val placement = insertPlacement(colony, hive.meta.id, day, to = day.plusDays(10))
        val inspection = insertInspection(colony, hive.meta.id, day.plusDays(3))
        later()

        assertEquals(WriteResult.Saved(Unit), hives.delete(hive.meta.id))

        assertNull(hives.observe(hive.meta.id).first())
        assertEquals(now.toEpochMilli().toString(), column("hive", hive.meta.id, "deletedAt"))
        assertEquals(hive.meta.id.toString(), column("colony_placement", placement, "hiveId"))
        assertNull(column("colony_placement", placement, "deletedAt"))
        assertEquals("1", column("colony_placement", placement, "version"))
        assertEquals(hive.meta.id.toString(), column("inspection", inspection, "hiveId"))
        assertNull(column("inspection", inspection, "deletedAt"))
    }

    @Test
    fun `changing or deleting an unknown hive reports not found`() = runTest {
        assertEquals(WriteResult.NotFound, hives.update(UUID.randomUUID(), HiveInput("V-1")))
        assertEquals(WriteResult.NotFound, hives.delete(UUID.randomUUID()))
    }

    @Test
    fun `LO-07 hives are read in natural order of their number`() = runTest {
        create("V-10")
        create("V-2")
        create("v-3")

        assertEquals(listOf("V-2", "v-3", "V-10"), hives.observeAll().first().map { it.number.value })
    }
}
