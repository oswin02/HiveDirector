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
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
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

/** SY-22 to SY-24: older dated records of the beekeeping data lie in a file per year (ADR 0090). Today is 2026-06-15. */
@RunWith(AndroidJUnit4::class)
class SyncYearFilesTest : DatabaseTest() {

    private val folder = FakeSyncFolder()
    private val uri = "content://folder"
    private val old = SyncArea.BeesYear(2019)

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

    private fun main() = (SyncFileCodec.decode(folder.text!!) as SyncDecodeResult.Ok).file

    private fun yearFile(area: SyncArea.BeesYear) = (SyncFileCodec.decode(folder.text(area)!!, area) as SyncDecodeResult.Ok).file

    @Test
    fun `SY-22 an inspection before the previous year goes to the file of its year, with its fingerprint in the main file`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2019-06-01")
        a.inspection(colony, "2026-05-01")

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertEquals(listOf("2019-06-01"), yearFile(old).items.map { (it as de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem.Live).record }
            .filterIsInstance<de.oswaldpitscheider.hivedirector.core.model.Inspection>().map { it.date.toString() })
        assertEquals(1, main().items.count { it.kind == de.oswaldpitscheider.hivedirector.core.model.sync.RecordKind.INSPECTION })
        assertEquals(mapOf(2019 to Sha256.hex(folder.text(old)!!.encodeToByteArray())), main().yearFiles)
    }

    @Test
    fun `SY-24 a change to a record of the current year writes the main file only, and nothing changed writes nothing`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2019-06-01")
        a.runner.syncOnce()
        later()
        a.inspection(colony, "2026-06-10")
        folder.writtenAreas.clear()

        a.runner.syncOnce()

        assertEquals(listOf<SyncArea>(SyncArea.Bees), folder.writtenAreas)
        later()
        folder.writtenAreas.clear()
        a.runner.syncOnce()
        assertTrue(folder.writtenAreas.isEmpty())
    }

    @Test
    fun `SY-23 a second device gets the records of the main file and of the year files`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2019-06-01")
        a.inspection(colony, "2026-05-01")
        a.runner.syncOnce()

        assertEquals(SyncStatus.Idle, b.runner.syncOnce())

        assertEquals(listOf("2019-06-01", "2026-05-01"), b.dates())
    }

    @Test
    fun `SY-23 a year file that is missing is written again from the local data`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2019-06-01")
        a.runner.syncOnce()
        folder.put(old, null)
        later(2 * 24 * 3600)

        assertEquals(SyncStatus.Idle, a.runner.syncOnce())

        assertTrue(folder.text(old) != null)
        assertEquals(listOf("2019-06-01"), a.dates())
    }

    @Test
    fun `SY-24 a year file whose fingerprint did not change is not read again`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2019-06-01")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        b.inspection(b.inspections.observeAll().first().let { b.colonies.observeAll().first().single() }, "2026-06-10")
        b.runner.syncOnce()
        folder.readAreas.clear()

        a.runner.syncOnce()

        assertFalse(old in folder.readAreas)
        assertEquals(listOf("2019-06-01", "2026-06-10"), a.dates())
    }

    @Test
    fun `SY-39 a year file written by a sync that stopped before the main file is read by the other device`() = runTest {
        val colony = a.colony()
        a.inspection(colony, "2019-06-01")
        a.runner.syncOnce()
        b.runner.syncOnce()
        later()
        b.inspection(b.colonies.observeAll().first().single(), "2019-07-01")
        folder.refusedWrites += SyncArea.Bees
        b.runner.syncOnce()
        folder.refusedWrites.clear()
        later(2 * 24 * 3600)

        a.runner.syncOnce()

        assertEquals(listOf("2019-06-01", "2019-07-01"), a.dates())
        assertEquals(colony.meta.id, a.colonies.observeAll().first().single().meta.id)
    }
}
