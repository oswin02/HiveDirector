package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncDecodeResult
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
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
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/** SY-26: files the cloud app made next to the beekeeping file are merged like a second device (ADR 0090). */
@RunWith(AndroidJUnit4::class)
class SyncConflictCopiesTest : DatabaseTest() {

    private val folder = FakeSyncFolder()
    private val uri = "content://folder"
    private val copy = "hivedirector-bees (1).json.gz"

    private inner class Device(val db: HiveDirectorDatabase, id: UUID) {
        private val deviceIds = DeviceIdProvider { id }
        val settings = FakeSettingsRepository().apply { syncFolder.value = uri }
        val colonies = RoomColonyRepository(db, clock, ids, deviceIds) { ZoneOffset.UTC }
        val inspections = RoomInspectionRepository(db, clock, ids, deviceIds) { ZoneOffset.UTC }
        val log = FakeErrorLog()
        val runner = SyncRunner(RoomSyncStore(db), folder, settings, clock, deviceIds, log, AttachmentSync(FakeAttachmentFiles(), FakeAttachmentFolder(), clock, log))

        suspend fun colony(): Colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        suspend fun inspection(colony: Colony, date: String) = inspections.create(InspectionInput(colonyId = colony.meta.id, date = LocalDate.parse(date)))
        suspend fun dates() = inspections.observeAll().first().map { it.date.toString() }.sorted()
    }

    private val otherDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
        .allowMainThreadQueries().build()
    private val a by lazy { Device(db, device) }
    private val b by lazy { Device(otherDb, UUID.fromString("7c1d2e3f-4a5b-4c6d-8e9f-0a1b2c3d4e5f")) }

    @After
    fun closeOther() = otherDb.close()

    /** Device b adds [block] to the shared file; what it wrote is then moved aside as a conflict copy, and the file is back as it was. */
    private suspend fun asConflictCopy(block: suspend () -> Unit) {
        val before = folder.text
        later()
        block()
        b.runner.syncOnce()
        folder.copies[copy] = folder.text!!
        folder.text = before
    }

    private fun notices() = a.settings.syncNotices.value.notices

    @Test
    fun `SY-26 a conflict copy with a change merges like a second device, and the notice counts it`() = runTest {
        val colony = a.colony()
        a.runner.syncOnce()
        b.runner.syncOnce()
        asConflictCopy { b.inspection(b.colonies.observeAll().first().single(), "2026-06-10") }
        later()

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(listOf("2026-06-10"), a.dates())
        assertTrue(SyncNotice.ConflictCopiesMerged(1) in notices())
        assertTrue(copy in folder.copies)
        assertEquals(colony.meta.id, a.colonies.observeAll().first().single().meta.id)
    }

    @Test
    fun `SY-26 a conflict copy with a deletion removes the record here too`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2026-06-10")
        a.runner.syncOnce()
        b.runner.syncOnce()
        asConflictCopy { b.inspections.delete(b.inspections.observeAll().first().single().meta.id) }
        later()

        a.runner.syncOnce()

        assertEquals(emptyList<String>(), a.dates())
        assertTrue(SyncNotice.ConflictCopiesMerged(1) in notices())
    }

    @Test
    fun `SY-26 a conflict copy that is damaged is skipped and noted, the sync goes on`() = runTest {
        a.colony()
        a.inspection(a.colonies.observeAll().first().single(), "2026-06-10")
        folder.copies[copy] = "no sync file"

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(listOf("2026-06-10"), a.dates())
        assertTrue(SyncNotice.ConflictCopiesSkipped(1) in notices())
        assertTrue(notices().none { it is SyncNotice.ConflictCopiesMerged })
    }

    @Test
    fun `SY-26 a conflict copy of a newer app is skipped and noted`() = runTest {
        a.colony()
        a.runner.syncOnce()
        folder.copies[copy] = folder.text!!.replace("\"formatVersion\":${SyncFileCodec.FORMAT_VERSION}", "\"formatVersion\":${SyncFileCodec.FORMAT_VERSION + 1}")
        later()

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(SyncNotice.ConflictCopiesSkipped(1) in notices())
    }

    @Test
    fun `SY-26 files that are not conflict copies are left alone`() = runTest {
        a.colony()
        folder.copies["notes.json.gz"] = "no sync file"
        folder.copies["hivedirector-bees.json.gz.bak"] = "no sync file"

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(notices().none { it is SyncNotice.ConflictCopiesSkipped || it is SyncNotice.ConflictCopiesMerged })
    }

    @Test
    fun `SY-28 a damaged copy that did not change is not read again, and the shortcut holds`() = runTest {
        a.colony()
        folder.copies[copy] = "no sync file"
        a.runner.syncOnce()
        later()
        a.runner.syncOnce()
        folder.readCopies.clear()
        later()

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(folder.readCopies.isEmpty())
        assertTrue(a.settings.lastSyncedFile.first()!!.copyStamps.isEmpty())
    }

    @Test
    fun `SY-28 a damaged copy that changed is read again`() = runTest {
        a.colony()
        folder.copies[copy] = "no sync file"
        a.runner.syncOnce()
        later()
        a.runner.syncOnce()
        folder.copies[copy] = "still no sync file, but longer"
        folder.readCopies.clear()
        later()

        a.runner.syncOnce()

        assertEquals(listOf(copy), folder.readCopies)
    }

    @Test
    fun `SY-28 a copy skipped by an older app version is read again`() = runTest {
        a.colony()
        folder.copies[copy] = "no sync file"
        a.runner.syncOnce()
        later()
        a.runner.syncOnce()
        val last = a.settings.lastSyncedFile.first()!!
        a.settings.lastSyncedFile.value = last.copy(skippedCopies = last.skippedCopies.mapValues { "0:" + it.value.substringAfter(':') })
        folder.readCopies.clear()
        later()

        a.runner.syncOnce()

        assertEquals(listOf(copy), folder.readCopies)
    }

    @Test
    fun `SY-26 a copy that was merged is not read again, and the shortcut of ADR 0039 still holds`() = runTest {
        a.colony()
        a.runner.syncOnce()
        b.runner.syncOnce()
        asConflictCopy { b.inspection(b.colonies.observeAll().first().single(), "2026-06-10") }
        later()
        a.runner.syncOnce()
        later()
        a.runner.syncOnce()
        folder.readCopies.clear()
        later()

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(folder.readCopies.isEmpty())
        assertTrue(a.settings.syncNotices.value.notices.any { it is SyncNotice.ConflictCopiesMerged })
    }

    @Test
    fun `SY-26 a new copy next to an unchanged main file is noticed`() = runTest {
        a.colony()
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        a.runner.syncOnce()
        asConflictCopy { b.inspection(b.colonies.observeAll().first().single(), "2026-06-10") }
        later()

        a.runner.syncOnce()

        assertEquals(listOf("2026-06-10"), a.dates())
        assertTrue(SyncNotice.ConflictCopiesMerged(1) in notices())
    }

    @Test
    fun `SY-26 a copy that the cloud app changed afterwards is merged again`() = runTest {
        a.colony()
        a.runner.syncOnce()
        b.runner.syncOnce()
        asConflictCopy { b.inspection(b.colonies.observeAll().first().single(), "2026-06-10") }
        later()
        a.runner.syncOnce()
        val main = folder.text
        later()
        b.inspection(b.colonies.observeAll().first().single(), "2026-06-11")
        b.runner.syncOnce()
        folder.copies[copy] = folder.text!!
        folder.text = main
        later()
        a.runner.syncOnce()

        assertEquals(listOf("2026-06-10", "2026-06-11"), a.dates())
    }

    @Test
    fun `SY-31 a conflict copy older than the main file does not replace the newer record`() = runTest {
        a.colony()
        a.runner.syncOnce()
        folder.copies[copy] = folder.text!!
        b.runner.syncOnce()
        later()
        val colony = b.colonies.observeAll().first().single()
        b.colonies.update(colony.meta.id, ColonyInput("Akazie"))
        b.runner.syncOnce()
        later()

        a.runner.syncOnce()

        assertEquals(listOf("Akazie"), a.colonies.observeAll().first().mapNotNull { it.name })
        assertTrue(folder.text!!.contains("\"Akazie\""))
        assertFalse(folder.text!!.contains("\"Linde\""))
    }
}
