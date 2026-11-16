package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFile
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFolder
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncFolder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** The business folder (BU-10 to BU-16, ADR 0076): its own file next to the beekeeping file, for the management. */
@RunWith(AndroidJUnit4::class)
class BusinessFolderSyncTest : DatabaseTest() {

    private val folder = FakeSyncFolder()
    private val bees = SyncArea.Bees
    private val business = SyncArea.Business

    /** One device with its own database; [withBusiness] says whether it has connected the business folder. */
    private inner class Device(val db: HiveDirectorDatabase, private val id: UUID, withBusiness: Boolean) {
        val settings = FakeSettingsRepository().apply {
            syncFolder.value = "content://bees"
            if (withBusiness) businessFolder.value = "content://business"
        }
        val store = RoomSyncStore(db)
        val log = FakeErrorLog()
        val runner = SyncRunner(
            store, folder, settings, clock, DeviceIdProvider { id }, log,
            AttachmentSync(FakeAttachmentFiles(), FakeAttachmentFolder().apply { now = this@BusinessFolderSyncTest.now }, clock, log),
        )

        private fun meta(n: Long) = RecordMeta(UUID(0, n), 1, now, id, null)

        suspend fun customer(n: Long, name: String) = db.syncDao().upsertCustomers(listOf(Customer(meta(n), name).toEntity(null)))
        suspend fun item(n: Long, name: String) = db.syncDao().upsertStockItems(listOf(StockItem(meta(n), name, StockKind.JARS, StockUnit.PIECE).toEntity(null)))
        suspend fun customers() = db.syncDao().allCustomers().map { it.name }
        suspend fun items() = db.syncDao().allStockItems().map { it.name }
    }

    private val otherDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
        .allowMainThreadQueries().build()
    private val thirdDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
        .allowMainThreadQueries().build()

    @After
    fun closeOthers() {
        otherDb.close()
        thirdDb.close()
    }

    @Test
    fun `BU-10 BU-11 the business records go to the business file, the stock to the beekeeping file`() = runTest {
        val management = Device(db, device, withBusiness = true)
        management.customer(1, "Hofladen Brixen")
        management.item(2, "Glas 500 g")

        assertEquals(SyncStatus.Idle, management.runner.syncOnce())

        assertTrue(folder.text(business)!!.contains("\"area\":\"business\""))
        assertTrue(folder.text(business)!!.contains("\"Hofladen Brixen\""))
        assertFalse(folder.text(bees)!!.contains("Hofladen"))
        assertTrue(folder.text(bees)!!.contains("\"Glas 500 g\""))
        assertEquals(0, management.store.unsyncedCount(business))
        assertEquals(mapOf(bees to SyncStatus.Idle, business to SyncStatus.Idle), management.runner.folderStates.value)
    }

    @Test
    fun `BU-10 BU-12 another device with the business folder receives the business records, one with only the beekeeping folder only the stock`() = runTest {
        val management = Device(db, device, withBusiness = true)
        val partner = Device(otherDb, UUID(0, 7), withBusiness = true)
        val staff = Device(thirdDb, UUID(0, 8), withBusiness = false)
        management.customer(1, "Hofladen Brixen")
        management.item(2, "Glas 500 g")

        management.runner.syncOnce()
        partner.runner.syncOnce()
        staff.runner.syncOnce()

        assertEquals(listOf("Hofladen Brixen"), partner.customers())
        assertEquals(emptyList<String>(), staff.customers())
        assertEquals(listOf("Glas 500 g"), staff.items())
    }

    @Test
    fun `BU-13 business records made before the folder is connected stay on the device and go to the folder at its first sync`() = runTest {
        val management = Device(db, device, withBusiness = false)
        management.customer(1, "Hofladen Brixen")

        management.runner.syncOnce()
        assertEquals(null, folder.text(business))
        assertFalse(folder.text(bees)!!.contains("Hofladen"))
        assertEquals(listOf("Hofladen Brixen"), management.customers())

        management.settings.businessFolder.value = "content://business"
        management.runner.syncOnce()
        assertTrue(folder.text(business)!!.contains("\"Hofladen Brixen\""))
    }

    @Test
    fun `BU-16 a file of another area in the business folder is damaged, and the beekeeping folder still syncs`() = runTest {
        val management = Device(db, device, withBusiness = true)
        folder.put(business, SyncFileCodec.encode(SyncFile.EMPTY))

        val end = management.runner.syncOnce()

        assertEquals(SyncStatus.Failed(SyncError.FILE_DAMAGED), end)
        assertEquals(SyncStatus.Failed(SyncError.FILE_DAMAGED), management.runner.folderStates.value[business])
        assertEquals(SyncStatus.Idle, management.runner.folderStates.value[bees])
    }

    @Test
    fun `BU-15 a successful sync of the business folder is remembered, a lost folder leaves the date as it was`() = runTest {
        val management = Device(db, device, withBusiness = true)

        management.runner.syncOnce()
        assertEquals(now, management.settings.lastBusinessSync.first())

        val before = now
        now = now.plusSeconds(3600)
        folder.lostAreas += business
        management.runner.syncOnce()
        assertEquals(before, management.settings.lastBusinessSync.first())
    }
}
