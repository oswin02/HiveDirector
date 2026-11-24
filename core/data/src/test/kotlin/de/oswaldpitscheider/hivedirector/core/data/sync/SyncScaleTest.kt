package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFileCompression
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFolder
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncFolder
import de.oswaldpitscheider.hivedirector.core.testing.ReferenceData
import de.oswaldpitscheider.hivedirector.core.testing.fastestMillis
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** LO-02 with the reference data of a large operation: about 340,000 records of ten years. */
@RunWith(AndroidJUnit4::class)
class SyncScaleTest : DatabaseTest() {

    @Test
    fun `LO-02 with the reference data and nothing changed, a sync run takes less than 2 s`() = runBlocking {
        val data = ReferenceData()
        val all: List<SyncedRecord> = data.apiaries + data.hives + data.colonies + data.placements + data.inspections + data.treatments + data.tasks + data.harvestBatches + data.harvestEntries
        val store = RoomSyncStore(db)
        // New records: none of them was read before, so every one is stored.
        store.save(all.map { SyncItem.Live(it) }, LocalRecords.NONE, Instant.EPOCH)
        check(store.read().items.size == all.size)
        val folder = FakeSyncFolder()
        val runner = SyncRunner(store, folder, FakeSettingsRepository().apply { syncFolder.value = "content://folder" }, clock, devices, FakeErrorLog(), AttachmentSync(FakeAttachmentFiles(), FakeAttachmentFolder(), clock, FakeErrorLog()))
        runner.syncOnce()

        val millis = fastestMillis(runs = 3, warmUp = 1) { runBlocking { runner.syncOnce() } }

        assertTrue("$millis ms", millis < 2_000)
    }

    @Test
    fun `LO-03 with two years of reference data the compressed file is smaller than 4 MB`() = runBlocking {
        val bytes = compressedBytes(ReferenceData(years = 2))

        assertTrue("$bytes bytes", bytes < 4 * 1024 * 1024)
    }

    @Test
    fun `LO-03 with ten years of reference data the compressed file is smaller than 12 MB`() = runBlocking {
        val bytes = compressedBytes(ReferenceData())

        assertTrue("$bytes bytes", bytes < 12 * 1024 * 1024)
    }

    private suspend fun compressedBytes(data: ReferenceData): Int {
        val all: List<SyncedRecord> = data.apiaries + data.hives + data.colonies + data.placements + data.inspections + data.treatments + data.tasks + data.harvestBatches + data.harvestEntries
        val store = RoomSyncStore(db)
        store.save(all.map { SyncItem.Live(it) }, LocalRecords.NONE, Instant.EPOCH)
        val folder = FakeSyncFolder()
        SyncRunner(store, folder, FakeSettingsRepository().apply { syncFolder.value = "content://folder" }, clock, devices, FakeErrorLog(), AttachmentSync(FakeAttachmentFiles(), FakeAttachmentFolder(), clock, FakeErrorLog())).syncOnce()
        return SyncFileCompression.compress(folder.text!!).size
    }

    @Test
    fun `LO-03 the beekeeping data is synced in hivedirector-bees json gz`() {
        org.junit.Assert.assertEquals("hivedirector-bees.json.gz", SafSyncFolder.FILE_NAME)
    }
}
