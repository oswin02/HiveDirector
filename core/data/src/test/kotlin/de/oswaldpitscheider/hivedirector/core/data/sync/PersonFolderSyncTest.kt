package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFolder
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncFolder
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

/** The person folders of the business area (BU-04 to BU-09, ADR 0070): one file per person next to the beekeeping file. */
@RunWith(AndroidJUnit4::class)
class PersonFolderSyncTest : DatabaseTest() {

    private val folder = FakeSyncFolder()
    private val bees = SyncArea.Bees
    private val hans = UUID(0, 101)
    private val anna = UUID(0, 102)
    private val hansFolder = SyncArea.Person(hans)
    private val annaFolder = SyncArea.Person(anna)

    /** One device with its own database; [persons] are the person folders it has connected. */
    private inner class Device(val db: HiveDirectorDatabase, id: UUID, vararg persons: UUID) {
        private val id = id
        private val deviceIds = DeviceIdProvider { id }
        val settings = FakeSettingsRepository().apply {
            syncFolder.value = "content://bees"
            personFolders.value = persons.associateWith { "content://person-$it" }
        }
        val log = FakeErrorLog()
        val store = RoomSyncStore(db)
        val runner = SyncRunner(
            store, folder, settings, clock, deviceIds, log,
            AttachmentSync(FakeAttachmentFiles(), FakeAttachmentFolder().apply { now = this@PersonFolderSyncTest.now }, clock, log),
        )

        private fun meta(n: Long) = RecordMeta(UUID(0, n), 1, now, id, null)

        suspend fun hours(person: UUID, n: Long, minutes: Int = 90) {
            db.syncDao().upsertTimeEntries(listOf(TimeEntry(meta(n), person, LocalDate.parse("2026-06-10"), minutes, ActivityType.INSPECTION).toEntity(null)))
        }

        suspend fun trip(person: UUID, n: Long) {
            db.syncDao().upsertTrips(listOf(Trip(meta(n), person, UUID(0, 900), LocalDate.parse("2026-06-10"), 42).toEntity(null)))
        }

        suspend fun vehicle(n: Long, name: String) {
            db.syncDao().upsertVehicles(listOf(Vehicle(meta(n), name).toEntity(null)))
        }

        suspend fun hoursOf(person: UUID) = db.syncDao().allTimeEntries().filter { it.personId == person }.map { it.meta.id }
        suspend fun vehicleNames() = db.syncDao().allVehicles().map { it.name }
    }

    private val otherDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
        .allowMainThreadQueries().build()
    private val second = UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f")

    @After
    fun closeOther() = otherDb.close()

    @Test
    fun `BU-04 the hours and trips of a person go to the file of that person, the vehicles to the beekeeping file`() = runTest {
        val a = Device(db, device, hans)
        a.hours(hans, 1)
        a.trip(hans, 2)
        a.vehicle(3, "Transporter")

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(folder.text(hansFolder)!!.contains("\"timeEntries\":[{"))
        assertTrue(folder.text(hansFolder)!!.contains("\"trips\":[{"))
        assertFalse(folder.text(bees)!!.contains("timeEntries"))
        assertTrue(folder.text(bees)!!.contains("\"Transporter\""))
        assertEquals(0, a.store.unsyncedCount(hansFolder))
    }

    @Test
    fun `BU-04 BU-07 another device with the folder of the person receives the hours, one with only the beekeeping folder does not`() = runTest {
        val a = Device(db, device, hans)
        val staff = Device(otherDb, second, hans)
        val without = Device(Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java).allowMainThreadQueries().build(), UUID(0, 5))
        a.hours(hans, 1)
        a.vehicle(3, "Transporter")

        a.runner.syncOnce()
        staff.runner.syncOnce()
        without.runner.syncOnce()

        assertEquals(listOf(UUID(0, 1)), staff.hoursOf(hans))
        assertEquals(emptyList<UUID>(), without.hoursOf(hans))
        assertEquals(listOf("Transporter"), without.vehicleNames())
        without.db.close()
    }

    @Test
    fun `BU-05 a device with the folders of two persons keeps the records of each in its own file, and a device with one sees only that one`() = runTest {
        val management = Device(db, device, hans, anna)
        val staff = Device(otherDb, second, anna)
        management.hours(hans, 1)
        management.hours(anna, 2)

        management.runner.syncOnce()
        staff.runner.syncOnce()

        assertTrue(folder.text(hansFolder)!!.contains(UUID(0, 1).toString()))
        assertFalse(folder.text(hansFolder)!!.contains(UUID(0, 2).toString()))
        assertEquals(listOf(UUID(0, 2)), staff.hoursOf(anna))
        assertEquals(emptyList<UUID>(), staff.hoursOf(hans))
    }

    @Test
    fun `BU-06 a person folder that cannot be reached does not stop the others, and each folder has its state`() = runTest {
        val a = Device(db, device, hans, anna)
        a.hours(hans, 1)
        a.hours(anna, 2)
        folder.lostAreas += hansFolder

        val end = a.runner.syncOnce()

        assertEquals(SyncStatus.Failed(SyncError.CONNECTION_LOST), end)
        assertEquals(
            mapOf(bees to SyncStatus.Idle, hansFolder to SyncStatus.Failed(SyncError.CONNECTION_LOST), annaFolder to SyncStatus.Idle),
            a.runner.folderStates.value,
        )
        assertTrue(folder.text(annaFolder)!!.contains(UUID(0, 2).toString()))
        assertEquals(1, a.store.unsyncedCount(hansFolder))
    }

    @Test
    fun `BU-04 SY-07 a file of another person in the folder is damaged for this folder and nothing is written to it`() = runTest {
        val a = Device(db, device, hans)
        a.hours(hans, 1)
        folder.put(hansFolder, "{\"format\":\"hivedirector-sync\",\"formatVersion\":10,\"area\":\"person\",\"personId\":\"${anna}\"," +
            "\"writtenAt\":null,\"writtenBy\":null,\"devices\":{},\"timeEntries\":[],\"trips\":[]}\n")
        val before = folder.text(hansFolder)

        val end = a.runner.syncOnce()

        assertEquals(SyncStatus.Failed(SyncError.FILE_DAMAGED), end)
        assertEquals(before, folder.text(hansFolder))
        assertEquals(SyncStatus.Idle, a.runner.folderStates.value[bees])
    }

    @Test
    fun `LO-02 BU-04 hours of a person without a connected folder do not keep the beekeeping sync from stopping early`() = runTest {
        val a = Device(db, device)
        a.hours(hans, 1)
        a.vehicle(3, "Transporter")
        a.runner.syncOnce()
        val writes = folder.writes

        a.runner.syncOnce()

        assertEquals(writes, folder.writes)
        assertTrue(a.hoursOf(hans).isNotEmpty())
    }

    @Test
    fun `BU-08 removing the records of other persons from the device keeps those of one person and the folder keeps them all`() = runTest {
        val a = Device(db, device, hans, anna)
        a.hours(hans, 1)
        a.hours(anna, 2)
        a.trip(anna, 3)
        a.runner.syncOnce()

        a.store.removePersonalRecordsExcept(hans)

        assertEquals(listOf(UUID(0, 1)), a.hoursOf(hans))
        assertEquals(emptyList<UUID>(), a.hoursOf(anna))
        assertEquals(emptyList<UUID>(), db.syncDao().allTrips().map { it.meta.id })
        assertTrue(folder.text(annaFolder)!!.contains(UUID(0, 2).toString()))

        a.store.removePersonalRecordsExcept(null)

        assertEquals(emptyList<UUID>(), a.hoursOf(hans))
    }

    @Test
    fun `BU-19 removing the records of other persons keeps the ones not in a folder yet and counts them`() = runTest {
        val a = Device(db, device, hans, anna)
        a.hours(anna, 1)
        a.runner.syncOnce()
        a.hours(anna, 2)
        a.trip(anna, 3)

        assertEquals(2, a.store.removePersonalRecordsExcept(hans))

        assertEquals(listOf(UUID(0, 2)), a.hoursOf(anna))
        assertEquals(listOf(UUID(0, 3)), db.syncDao().allTrips().map { it.meta.id })
    }
}
