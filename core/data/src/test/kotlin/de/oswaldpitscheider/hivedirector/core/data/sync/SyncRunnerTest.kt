package de.oswaldpitscheider.hivedirector.core.data.sync

import kotlinx.coroutines.launch
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncDecodeResult
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomMedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFolder
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncFolder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

// Sync format, "Tests – Sync run": Robolectric with in-memory databases and a fake file.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SyncRunnerTest : DatabaseTest() {

    private val folder = FakeSyncFolder()
    private val attachmentFolder = FakeAttachmentFolder().apply { now = this@SyncRunnerTest.now }
    private val uri = "content://folder"

    /** One device: its own database, settings and device ID, sharing [folder] and the clock. */
    private inner class Device(val db: HiveDirectorDatabase, id: UUID) {
        private val deviceIds = DeviceIdProvider { id }
        val settings = FakeSettingsRepository().apply { syncFolder.value = uri }
        val colonies = RoomColonyRepository(db, clock, ids, deviceIds) { ZoneOffset.UTC }
        val store = RoomSyncStore(db)
        val log = FakeErrorLog()
        val files = FakeAttachmentFiles()
        val attachments = RoomAttachmentRepository(db, clock, ids, deviceIds)
        val runner = SyncRunner(store, folder, settings, clock, deviceIds, log, AttachmentSync(files, attachmentFolder, clock, log))

        /** A photo on this device: its file is stored here, its record is in the database. */
        suspend fun photo(inspection: Inspection, content: String): Attachment {
            val bytes = content.encodeToByteArray()
            val input = AttachmentInput(inspectionId = inspection.meta.id, kind = AttachmentKind.PHOTO, hash = Sha256.hex(bytes), mimeType = Attachment.MIME_JPEG, sizeBytes = bytes.size)
            files.put(input.hash + ".jpg", bytes)
            return (attachments.add(input) as WriteResult.Saved).value
        }

        suspend fun colony(name: String): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value
        suspend fun inspection(colony: Colony) =
            RoomInspectionRepository(db, clock, ids, deviceIds) { ZoneOffset.UTC }.create(InspectionInput(colonyId = colony.meta.id, date = LocalDate.parse("2026-06-15")))
        suspend fun colonyNames() = colonies.observeAll().first().mapNotNull { it.name }.sorted()
        suspend fun unsynced() = store.observeUnsynced().first()
    }

    private val otherDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
        .allowMainThreadQueries().build()
    private val a by lazy { Device(db, device) }
    private val b by lazy { Device(otherDb, UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f")) }

    @After
    fun closeOther() = otherDb.close()

    @Test
    fun `the first sync with no file creates it`() = runTest {
        a.colony("Linde")

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(folder.text!!.contains("\"Linde\""))
        assertEquals(now, a.settings.lastSuccessfulSync.value)
        assertEquals(SyncNotices.NONE, a.settings.syncNotices.value)
    }

    @Test
    fun `SY-01 without a sync folder nothing is read or written`() = runTest {
        a.settings.syncFolder.value = null

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(0, folder.reads)
        assertNull(a.settings.lastSuccessfulSync.value)
    }

    @Test
    fun `SY-16 two devices sharing one file end up with the same data, without any account`() = runTest {
        a.colony("Linde")
        b.colony("Akazie")

        a.runner.syncOnce()
        b.runner.syncOnce()
        a.runner.syncOnce()

        assertEquals(listOf("Akazie", "Linde"), a.colonyNames())
        assertEquals(listOf("Akazie", "Linde"), b.colonyNames())
    }

    @Test
    fun `after a sync every record counts as synced, so the sync's own writes start no further sync`() = runTest {
        a.colony("Linde")
        assertEquals(1, a.unsynced())

        a.runner.syncOnce()

        assertEquals(0, a.unsynced())
    }

    @Test
    fun `a deletion on one device reaches the other one`() = runTest {
        val linde = a.colony("Linde")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()

        a.colonies.delete(linde.meta.id)
        a.runner.syncOnce()
        b.runner.syncOnce()

        assertEquals(emptyList<String>(), b.colonyNames())
    }

    @Test
    fun `SY-17 a concurrent edit gives a notice on the device that syncs it`() = runTest {
        val linde = a.colony("Linde")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        b.colonies.update(linde.meta.id, ColonyInput("Linde B"))
        later()
        a.colonies.update(linde.meta.id, ColonyInput("Linde A"))
        a.colonies.update(linde.meta.id, ColonyInput("Linde A2"))

        b.runner.syncOnce()
        a.runner.syncOnce()

        assertEquals(listOf("Linde A2"), a.colonyNames())
        assertTrue(a.settings.syncNotices.value.notices.single() is SyncNotice.ChangeOverwritten)
        assertTrue(a.settings.syncNotices.value.unread)
    }

    @Test
    fun `tombstones older than 180 days are removed on both sides`() = runTest {
        val linde = a.colony("Linde")
        a.colonies.delete(linde.meta.id)
        a.runner.syncOnce()
        assertTrue(folder.text!!.contains(linde.meta.id.toString()))

        now += Duration.ofDays(181)
        a.runner.syncOnce()

        assertFalse(folder.text!!.contains(linde.meta.id.toString()))
        assertEquals(0, db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM colony").use { it.moveToFirst(); it.getInt(0) })
    }

    @Test
    fun `SY-11 a device that has not synced for more than 180 days is told, and the sync still runs`() = runTest {
        a.runner.syncOnce()
        now += Duration.ofDays(181)
        a.colony("Linde")

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(listOf(SyncNotice.LongTimeNoSync), a.settings.syncNotices.value.notices)
        assertTrue(folder.text!!.contains("\"Linde\""))
    }

    @Test
    fun `SY-06 a lost folder permission leaves local data unchanged`() = runTest {
        a.colony("Linde")
        folder.lost = true

        assertEquals(SyncStatus.Failed(SyncError.CONNECTION_LOST), a.runner.syncOnce())

        assertEquals(1, a.unsynced())
        assertEquals(listOf("Linde"), a.colonyNames())
        assertNull(a.settings.lastSuccessfulSync.value)
    }

    @Test
    fun `SY-07 a damaged file is not written, local data stays unchanged`() = runTest {
        a.colony("Linde")
        folder.text = "{ not a sync file"

        assertEquals(SyncStatus.Failed(SyncError.FILE_DAMAGED), a.runner.syncOnce())

        assertEquals("{ not a sync file", folder.text)
        assertEquals(0, folder.writes)
        assertEquals(1, a.unsynced())
    }

    @Test
    fun `SY-08 a file of a newer app version is not written and asks for an update`() = runTest {
        a.runner.syncOnce()
        folder.text = folder.text!!.replace("\"formatVersion\":${SyncFileCodec.FORMAT_VERSION}", "\"formatVersion\":99")
        val before = folder.text
        a.colony("Linde")

        assertEquals(SyncStatus.Failed(SyncError.UPDATE_NEEDED), a.runner.syncOnce())

        assertEquals(before, folder.text)
        assertEquals(1, a.unsynced())
    }

    @Test
    fun `SY-14 the file holds no device-local data`() = runTest {
        a.colony("Linde")
        a.settings.reminderTime.value = LocalTime.of(6, 30)

        a.runner.syncOnce()

        val file = folder.text!!
        listOf("syncedVersion", "reminderTime", "seasonIntervals", "labelPage", "syncFolder", "06:30").forEach {
            assertFalse(it, file.contains(it))
        }
    }

    /** Rows inserted, updated or deleted in [db] since it was opened. */
    private fun HiveDirectorDatabase.changes(): Long =
        openHelper.writableDatabase.query("SELECT total_changes()").use { it.moveToFirst(); it.getLong(0) }

    @Test
    fun `LO-02 a sync without any change writes neither the database nor the file`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        val writes = folder.writes
        val changes = db.changes()
        later()

        a.runner.syncOnce()

        assertEquals(writes, folder.writes)
        assertEquals(changes, db.changes())
    }

    @Test
    fun `LO-02 a sync writes into the database only the records the merge changed`() = runTest {
        val linde = a.colony("Linde")
        a.colony("Akazie")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        b.inspection(linde)
        b.runner.syncOnce()
        val changes = db.changes()

        a.runner.syncOnce()

        assertEquals(1, db.changes() - changes)
    }

    @Test
    fun `LO-02 an unchanged file is written again when this device's last sync in it is more than a day old`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        val writes = folder.writes
        later(seconds = 25 * 60 * 60)

        a.runner.syncOnce()

        assertEquals(writes + 1, folder.writes)
    }

    @Test
    fun `LO-02 a run without any change stops after reading the file and keeps the notices of the last sync`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        val kept = SyncNotices(listOf(SyncNotice.VerifyFailed), unread = false)
        a.settings.setSyncNotices(kept)
        val reads = folder.reads
        later()

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(kept, a.settings.syncNotices.value)
        assertEquals(reads + 1, folder.reads)
        assertEquals(clock.now(), a.settings.lastSuccessfulSync.value)
    }

    @Test
    fun `LO-02 a local change after the last sync makes the next run a full one`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        later()
        a.colony("Akazie")

        a.runner.syncOnce()

        assertTrue(folder.text!!.contains("\"Akazie\""))
        assertEquals(0, a.unsynced())
    }

    @Test
    fun `LO-02 a file changed by another device is merged although nothing changed here`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        b.runner.syncOnce()
        b.colony("Akazie")
        b.runner.syncOnce()
        later()

        a.runner.syncOnce()

        assertEquals(listOf("Akazie", "Linde"), a.colonyNames())
    }

    @Test
    fun `a file that read back differently is not remembered, so the next run repairs it`() = runTest {
        folder.onWrite = { it.replace("\"Linde\"", "\"Linde (1)\"") }
        a.colony("Linde")
        a.runner.syncOnce()
        folder.onWrite = { it }
        val writes = folder.writes
        later()

        a.runner.syncOnce()

        assertEquals(writes + 1, folder.writes)
        assertEquals(emptyList<SyncNotice>(), a.settings.syncNotices.value.notices)
    }

    @Test
    fun `a file that reads back differently gives a notice`() = runTest {
        folder.onWrite = { it.replace("\"Linde\"", "\"Linde (1)\"") }
        a.colony("Linde")

        a.runner.syncOnce()

        assertEquals(listOf(SyncNotice.VerifyFailed), a.settings.syncNotices.value.notices)
    }

    @Test
    fun `ER-08 a sync run leaves its start and its result in the trail`() = runTest {
        a.runner.syncOnce()
        folder.lost = true
        a.runner.syncOnce()

        assertEquals(listOf("Sync started", "Sync ended: ok", "Sync started", "Sync ended: connection lost"), a.log.steps)
    }

    @Test
    fun `ER-03 a sync folder that cannot be read or written is logged`() = runTest {
        folder.lost = true

        a.runner.syncOnce()

        assertEquals(listOf(ErrorArea.SYNC_FOLDER to "Sync folder not reachable"), a.log.problems)
    }

    @Test
    fun `ER-03 a damaged sync file is logged with its reason`() = runTest {
        folder.text = "[]"

        a.runner.syncOnce()

        assertEquals(listOf(ErrorArea.SYNC to "Sync file damaged: no JSON object"), a.log.problems)
        assertEquals("Sync ended: file damaged", a.log.steps.last())
    }

    @Test
    fun `ER-03 a sync file of a newer app version is logged`() = runTest {
        a.runner.syncOnce()
        folder.text = folder.text!!.replace("\"formatVersion\":${SyncFileCodec.FORMAT_VERSION}", "\"formatVersion\":99")

        a.runner.syncOnce()

        assertEquals(listOf(ErrorArea.SYNC to "Sync file needs a newer app: format version 99"), a.log.problems)
    }

    @Test
    fun `ER-03 a sync file that reads back differently is logged`() = runTest {
        folder.onWrite = { it.replace("\"Linde\"", "\"Linde (1)\"") }
        a.colony("Linde")

        a.runner.syncOnce()

        assertEquals(listOf(ErrorArea.SYNC to "Sync file read back differs from what was written"), a.log.problems)
    }

    @Test
    fun `SY-05 only one sync runs at a time, and triggers during it schedule exactly one more`() = runTest {
        a.runner.start(backgroundScope)
        folder.gate = CompletableDeferred()

        a.runner.requestSync()
        runCurrent()
        assertEquals(SyncStatus.Running, a.runner.status.value)
        repeat(3) { a.runner.requestSync() }
        runCurrent()
        assertEquals(1, folder.reads)

        folder.gate!!.complete(Unit)
        // The database works on its own threads, so wait in real time.
        withContext(Dispatchers.Default) {
            withTimeout(10_000) { while (folder.reads < 3 || a.runner.status.value != SyncStatus.Idle) delay(10) }
        }
        // Real time once more: a third run would start within this pause. Nothing on a test clock can show that no
        // run follows, so this short wait stays; if the test ever wobbles, lengthen it rather than drop it.
        delay(100)

        // Two runs in all: the first reads the file and again to check what it wrote; the second finds the file
        // up to date, so it neither writes nor reads it back (LO-02).
        assertEquals(3, folder.reads)
    }

    @Test
    fun `SY-04 SY-16 a changed container reaches the other device and counts as a change to sync`() = runTest {
        val containersA = RoomHarvestContainerRepository(db, clock, ids, UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f").let { id -> DeviceIdProvider { id } })
        val containerB = RoomHarvestContainerRepository(otherDb, clock, ids, DeviceIdProvider { UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f") })
        val container = (containersA.create(HarvestContainerInput("Eimer 1")) as WriteResult.Saved).value
        a.runner.syncOnce()
        b.runner.syncOnce()
        later(60)

        containersA.update(container.meta.id, HarvestContainerInput("Eimer 2"))
        assertEquals(1, a.unsynced())
        a.runner.syncOnce()
        b.runner.syncOnce()

        assertEquals(0, a.unsynced())
        assertEquals(listOf("Eimer 2"), containerB.observeAll().first().map { it.name })
    }

    @Test
    fun `AT-04 the file of a photo is written to the folder, and the sync file lists the photo`() = runTest {
        val inspection = (a.inspection(a.colony("Linde")) as WriteResult.Saved).value
        val photo = a.photo(inspection, "photo one")

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(setOf(photo.fileKey), attachmentFolder.files.keys)
        assertTrue(folder.text!!.contains(photo.hash))
    }

    @Test
    fun `AT-05 another device loads the file after the merge and has the photo`() = runTest {
        val inspection = (a.inspection(a.colony("Linde")) as WriteResult.Saved).value
        val photo = a.photo(inspection, "photo one")
        a.runner.syncOnce()

        assertEquals(SyncStatus.Idle, b.runner.syncOnce())

        assertEquals(listOf(photo.meta.id), b.attachments.observePhotos(inspection.meta.id).first().map { it.meta.id })
        assertEquals(setOf(photo.fileKey), b.files.keys())
    }

    @Test
    fun `AT-05 a file that has not arrived does not fail the sync and is loaded by a later run, also when nothing else changed`() = runTest {
        val inspection = (a.inspection(a.colony("Linde")) as WriteResult.Saved).value
        val photo = a.photo(inspection, "photo one")
        a.runner.syncOnce()
        attachmentFolder.notDelivered += photo.fileKey

        assertEquals(SyncStatus.Idle, b.runner.syncOnce())
        assertTrue(b.files.keys().isEmpty())

        attachmentFolder.notDelivered.clear()
        assertEquals(SyncStatus.Idle, b.runner.syncOnce())

        assertEquals(setOf(photo.fileKey), b.files.keys())
    }

    @Test
    fun `AT-04 a folder that cannot be written for files is a lost connection and the sync file is not written`() = runTest {
        val inspection = (a.inspection(a.colony("Linde")) as WriteResult.Saved).value
        a.photo(inspection, "photo one")
        attachmentFolder.readOnly = true

        assertEquals(SyncStatus.Failed(SyncError.CONNECTION_LOST), a.runner.syncOnce())

        assertNull(folder.text)
    }

    @Test
    fun `AT-08 once the deleted photo is purged with its tombstone, the file goes from the folder and the devices`() = runTest {
        val inspection = (a.inspection(a.colony("Linde")) as WriteResult.Saved).value
        val photo = a.photo(inspection, "photo one")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later(60)
        a.attachments.delete(photo.meta.id)
        a.runner.syncOnce()
        b.runner.syncOnce()
        assertEquals(setOf(photo.fileKey), attachmentFolder.files.keys)

        now = now.plus(SyncRunner.TOMBSTONE_LIFETIME).plus(Duration.ofDays(1))
        attachmentFolder.now = now
        a.runner.syncOnce()
        b.runner.syncOnce()

        assertTrue(attachmentFolder.files.isEmpty())
        assertTrue(a.files.keys().isEmpty())
        assertTrue(b.files.keys().isEmpty())
    }

    @Test
    fun `TR-08 a purchase with its receipt and the link of a treatment reach the other device`() = runTest {
        val deviceA = DeviceIdProvider { device }
        val purchases = RoomMedicinePurchaseRepository(db, clock, ids, deviceA) { ZoneOffset.UTC }
        val treatments = RoomTreatmentRepository(db, clock, ids, deviceA) { ZoneOffset.UTC }
        val colony = a.colony("Linde")
        val purchase = (purchases.create(MedicinePurchaseInput(product = "Oxalsäure", purchasedOn = LocalDate.parse("2026-06-01"), batchNumber = "B-17")) as WriteResult.Saved).value
        val bytes = "receipt".encodeToByteArray()
        val receipt = AttachmentInput(purchaseId = purchase.meta.id, kind = AttachmentKind.RECEIPT, hash = Sha256.hex(bytes), mimeType = Attachment.MIME_PDF, sizeBytes = bytes.size, fileName = "rechnung.pdf")
        a.files.put(receipt.hash + ".pdf", bytes)
        a.attachments.add(receipt)
        val treatment = (treatments.create(TreatmentInput(colony.meta.id, LocalDate.parse("2026-06-10"), product = "Oxalsäure", withdrawalDays = 0, purchaseId = purchase.meta.id)) as WriteResult.Saved).value

        a.runner.syncOnce()
        b.runner.syncOnce()

        val onB = RoomMedicinePurchaseRepository(otherDb, clock, ids, DeviceIdProvider { UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f") }) { ZoneOffset.UTC }
        assertEquals(listOf("Oxalsäure" to "B-17"), onB.observeAll().first().map { it.product to it.batchNumber })
        assertEquals(listOf("rechnung.pdf"), b.attachments.observeReceipts(purchase.meta.id).first().map { it.fileName })
        assertEquals(setOf(receipt.hash + ".pdf"), b.files.keys())
        val treatmentOnB = otherDb.treatmentDao().findLive(treatment.meta.id)
        assertEquals(purchase.meta.id, treatmentOnB?.purchaseId)
    }

    @Test
    fun `SY-30 a change whose file could not be written stays unsynced, and the next sync writes it`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        later()
        a.colony("Akazie")
        folder.refusedWrites += SyncArea.Bees

        assertTrue(a.runner.syncOnce() is SyncStatus.Failed)

        assertEquals(1, a.unsynced())
        folder.refusedWrites.clear()
        later()
        a.runner.syncOnce()
        assertTrue(folder.text!!.contains("\"Akazie\""))
        assertEquals(0, a.unsynced())
    }

    @Test
    fun `SY-32 an unexpected error ends the sync as interrupted, is logged, and leaves the change unsynced`() = runTest {
        a.colony("Linde")
        folder.failures[SyncArea.Bees] = IllegalStateException("provider failed")

        assertEquals(SyncStatus.Failed(SyncError.INTERRUPTED), a.runner.syncOnce())

        assertEquals(listOf(ErrorArea.SYNC), a.log.errors.map { it.first })
        assertEquals(1, a.unsynced())
        assertEquals("Sync ended: interrupted", a.log.steps.last())
        folder.failures.clear()
        assertEquals(SyncStatus.Idle, a.runner.syncOnce())
    }

    @Test
    fun `SY-35 a device back after 200 days removes a record deleted and cleaned up meanwhile, and keeps one it changed`() = runTest {
        a.colony("Linde")
        val akazie = a.colony("Akazie")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        b.colonies.observeAll().first().forEach { b.colonies.delete(it.meta.id) }
        b.runner.syncOnce()
        now = now.plus(Duration.ofDays(100))
        b.runner.syncOnce()
        now = now.plus(Duration.ofDays(100))
        b.runner.syncOnce()
        a.colonies.update(akazie.meta.id, ColonyInput("Akazie neu"))

        a.runner.syncOnce()

        assertEquals(listOf("Akazie neu"), a.colonyNames())
        assertFalse(folder.text!!.contains("\"Linde\""))
        b.runner.syncOnce()
        assertEquals(listOf("Akazie neu"), b.colonyNames())
    }

    @Test
    fun `SY-36 a deletion dated before the cleanup by a wrong clock is not undone`() = runTest {
        val linde = a.colony("Linde")
        a.runner.syncOnce()
        b.runner.syncOnce()
        val right = now.plusSeconds(60)
        now = right.minus(Duration.ofDays(365))
        a.colonies.delete(linde.meta.id)
        now = right

        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        a.runner.syncOnce()

        assertEquals(emptyList<String>(), a.colonyNames())
        assertEquals(emptyList<String>(), b.colonyNames())
    }

    @Test
    fun `SY-36 a clock more than a day behind the last sync in the file gives a notice`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        now = now.minus(Duration.ofDays(2))
        a.colony("Akazie")

        a.runner.syncOnce()

        assertTrue(SyncNotice.ClockWrong in a.settings.syncNotices.value.notices)
    }

    @Test
    fun `SY-38 a device whose last sync is more than 360 days old is left out of the device list`() = runTest {
        a.colony("Linde")
        a.runner.syncOnce()
        now = now.plus(Duration.ofDays(400))

        b.runner.syncOnce()

        val file = (SyncFileCodec.decode(folder.text!!) as SyncDecodeResult.Ok).file
        assertEquals(setOf(UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f")), file.devices.keys)
    }

    @Test
    fun `BU-18 a block that needs no sync waits for the running sync`() = runTest {
        a.colony("Linde")
        val gate = CompletableDeferred<Unit>()
        folder.gate = gate
        val sync = launch { a.runner.syncOnce() }
        runCurrent()
        var ran = false

        val block = launch { a.runner.exclusive { ran = true } }
        runCurrent()

        assertFalse(ran)
        gate.complete(Unit)
        sync.join()
        block.join()
        assertTrue(ran)
    }
}
