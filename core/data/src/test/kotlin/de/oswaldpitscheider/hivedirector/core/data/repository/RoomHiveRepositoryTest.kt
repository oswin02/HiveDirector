package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.ZoneOffset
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

    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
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

    private val today get() = now.atZone(ZoneOffset.UTC).toLocalDate()

    private suspend fun apiary(name: String) =
        (RoomApiaryRepository(db, clock, ids, devices) { ZoneOffset.UTC }.create(ApiaryInput(name)) as WriteResult.Saved).value.meta.id

    @Test
    fun `WA-11 a new hive with an apiary stands there from today, and its history lists the stays`() = runTest {
        val home = apiary("Obstwiese")

        val hive = (hives.create(HiveInput("V-1", apiaryId = home)) as WriteResult.Saved).value

        assertEquals(home, hives.observe(hive.meta.id).first()!!.apiaryId)
        val stay = hives.observeStays(hive.meta.id).first().single()
        assertEquals(home to today, stay.apiaryId to stay.from)
        assertNull(stay.to)
    }

    @Test
    fun `WA-12 a migration moves all chosen hives on the day, and a wrong date moves none`() = runTest {
        val home = apiary("Obstwiese")
        val crop = apiary("Raps")
        val v1 = (hives.create(HiveInput("V-1", apiaryId = home)) as WriteResult.Saved).value
        val v2 = (hives.create(HiveInput("V-2", apiaryId = home)) as WriteResult.Saved).value

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            hives.migrate(listOf(v1.meta.id, v2.meta.id), crop, today.plusDays(1)),
        )
        assertEquals(home, hives.observe(v1.meta.id).first()!!.apiaryId)

        assertEquals(WriteResult.Saved(Unit), hives.migrate(listOf(v1.meta.id, v2.meta.id), crop, today))

        assertEquals(listOf(crop, crop), hives.observeAll().first().map { it.apiaryId })
        val history = hives.observeStays(v1.meta.id).first()
        assertEquals(listOf(crop, home), history.map { it.apiaryId })
        assertEquals(today, history.last().to)
        assertEquals(4, hives.observeAllStays().first().size)
    }

    @Test
    fun `WA-13 editing a hive does not change its apiary`() = runTest {
        val home = apiary("Obstwiese")
        val crop = apiary("Raps")
        val hive = (hives.create(HiveInput("V-1", apiaryId = home)) as WriteResult.Saved).value

        hives.update(hive.meta.id, HiveInput("V-1", name = "Blau", apiaryId = crop))

        assertEquals(home, hives.observe(hive.meta.id).first()!!.apiaryId)
    }

    @Test
    fun `WA-11 deleting a hive deletes its stays with it`() = runTest {
        val hive = (hives.create(HiveInput("V-1", apiaryId = apiary("Obstwiese"))) as WriteResult.Saved).value

        hives.delete(hive.meta.id)

        assertEquals(emptyList<Any>(), hives.observeAllStays().first())
        val stayId = db.openHelper.readableDatabase.query("SELECT id FROM hive_stay").use { it.moveToFirst(); java.util.UUID.fromString(it.getString(0)) }
        assertEquals(column("hive", hive.meta.id, "deletedAt"), column("hive_stay", stayId, "deletedAt"))
    }

    @Test
    fun `HT-01 a hive keeps its predefined or own type`() = runTest {
        val own = java.util.UUID.randomUUID()
        val zander = (hives.create(HiveInput(number = "V-1", type = HiveType.ZANDER)) as WriteResult.Saved).value

        assertEquals(HiveType.ZANDER, hives.observe(zander.meta.id).first()!!.type)
        hives.update(zander.meta.id, HiveInput(number = "V-1", ownTypeId = own))
        val read = hives.observe(zander.meta.id).first()!!
        assertEquals(null, read.type)
        assertEquals(own, read.ownTypeId)
    }

    @Test
    fun `HT-09 the selected hives get a type at once or lose it, all or none, and the count says how many changed`() = runTest {
        val v1 = (hives.create(HiveInput(number = "V-1", type = HiveType.DADANT)) as WriteResult.Saved).value
        val v2 = (hives.create(HiveInput(number = "V-2")) as WriteResult.Saved).value

        assertEquals(WriteResult.Saved(1), hives.setType(listOf(v1.meta.id, v2.meta.id), HiveType.DADANT, null))
        assertEquals(listOf(HiveType.DADANT, HiveType.DADANT), hives.observeAll().first().map { it.type })
        assertEquals(2, hives.observe(v2.meta.id).first()!!.meta.version)

        assertEquals(WriteResult.NotFound, hives.setType(listOf(v1.meta.id, java.util.UUID.randomUUID()), null, null))
        assertEquals(listOf(HiveType.DADANT, HiveType.DADANT), hives.observeAll().first().map { it.type })

        assertEquals(WriteResult.Saved(2), hives.setType(listOf(v1.meta.id, v2.meta.id), null, null))
        assertEquals(listOf(null, null), hives.observeAll().first().map { it.type })
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.HIVE_TWO_TYPES)),
            hives.setType(listOf(v1.meta.id), HiveType.DADANT, java.util.UUID.randomUUID()),
        )
    }
}

