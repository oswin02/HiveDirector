package de.oswaldpitscheider.hivedirector.feature.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordKind
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordSubject
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.DatabaseSize
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentOverview
import de.oswaldpitscheider.hivedirector.core.testing.FakeDatabaseSize
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonalRecords
import de.oswaldpitscheider.hivedirector.core.testing.FakeBusinessRecords
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncFolder
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.util.UUID

class SyncViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val settings = FakeSettingsRepository()
    private val service = FakeSyncService()
    private val folder = FakeSyncFolder()
    private val attachments = FakeAttachmentOverview()
    private val people = FakePersonRepository()
    private val personalRecords = FakePersonalRecords()
    private val businessRecords = FakeBusinessRecords()
    private val databaseSize = FakeDatabaseSize()
    private val permissions = object : FolderPermissions {
        val held = mutableListOf<String>()
        override fun persist(uri: String) {
            held += uri
        }
        override fun release(uri: String) {
            held -= uri
        }
    }
    private val viewModel by lazy { SyncViewModel(settings, service, folder, permissions, attachments, people, personalRecords, businessRecords, databaseSize) }
    private val state get() = viewModel.state.value

    private val drive = "content://com.google.android.apps.docs.storage/tree/acc%3D1%3Bdoc%3Dencoded%3DHiveDirector"
    private val nextcloud = "content://com.nextcloud.client.documents/tree/bienen"

    @Test
    fun `AT-13 the screen shows the loading period, this and last season by default, and a choice is kept on the device`() {
        assertEquals(AttachmentLoadPeriod.THIS_AND_LAST_SEASON, viewModel.state.value.attachmentLoadPeriod)

        viewModel.setAttachmentLoadPeriod(AttachmentLoadPeriod.LAST_3_YEARS)

        assertEquals(AttachmentLoadPeriod.LAST_3_YEARS, settings.attachmentLoadPeriod.value)
        assertEquals(AttachmentLoadPeriod.LAST_3_YEARS, viewModel.state.value.attachmentLoadPeriod)
    }

    @Test
    fun `SY-01 without a folder sync is off and the screen says so`() {
        assertFalse(state.loading)
        assertNull(state.folderUri)
        assertEquals(SyncStatus.Idle, state.status)
    }

    @Test
    fun `SY-02 and SY-03 a folder from any provider is kept with a lasting permission and synced right away`() {
        viewModel.choose(drive)

        assertEquals(listOf(drive), permissions.held)
        assertEquals(drive, settings.syncFolder.value)
        assertEquals(1, service.requests)
        assertEquals("HiveDirector", state.folderName)
    }

    @Test
    fun `SY-06 after a lost connection another folder replaces the old one`() {
        viewModel.choose(drive)
        service.status.value = SyncStatus.Failed(SyncError.CONNECTION_LOST)

        viewModel.choose(nextcloud)

        assertEquals(listOf(nextcloud), permissions.held)
        assertEquals(nextcloud, settings.syncFolder.value)
    }

    @Test
    fun `SY-12 the screen shows the folder, the last successful sync and the state`() {
        val at = Instant.parse("2026-11-01T07:00:00Z")
        settings.syncFolder.value = nextcloud
        settings.lastSuccessfulSync.value = at
        service.status.value = SyncStatus.Running

        assertEquals("HiveDirector", state.folderName)
        assertEquals(at, state.lastSync)
        assertEquals(SyncStatus.Running, state.status)
    }

    @Test
    fun `SY-04 the user starts a sync by hand`() {
        settings.syncFolder.value = nextcloud

        viewModel.syncNow()

        assertEquals(1, service.requests)
    }

    @Test
    fun `SY-13 disconnecting gives up the folder and its permission`() {
        viewModel.choose(drive)

        viewModel.disconnect()

        assertNull(settings.syncFolder.value)
        assertEquals(emptyList<String>(), permissions.held)
        assertNull(state.folderUri)
    }

    @Test
    fun `without a folder an old error is not shown`() {
        service.status.value = SyncStatus.Failed(SyncError.FILE_DAMAGED)

        assertEquals(SyncStatus.Idle, state.status)
    }

    @Test
    fun `SY-20 the notices of the last sync are shown and marked as seen`() {
        val notice = SyncNotice.ChangeOverwritten(RecordSubject(RecordKind.COLONY, UUID.randomUUID(), "Linde", null))
        settings.syncNotices.value = SyncNotices(listOf(notice), unread = true)

        assertEquals(listOf(notice), state.notices)
        viewModel.noticesSeen()

        assertEquals(SyncNotices(listOf(notice), unread = false), settings.syncNotices.value)
        assertTrue(state.notices.isNotEmpty())
    }

    @Test
    fun `AT-10 the screen shows how many attachments this phone has, their space and the files still to load`() {
        assertEquals(AttachmentStatus.NONE, state.attachments)

        attachments.status.value = AttachmentStatus(count = 12, bytes = 4_800_000, toLoad = 3, damaged = 1)

        assertEquals(AttachmentStatus(12, 4_800_000, 3, 1), state.attachments)
    }

    private val hans = person("Hans")
    private val anna = person("Anna")
    private val gone = person("Franz", active = false)

    @Test
    fun `BU-04 a person folder is kept with a lasting permission, remembered for its person and synced right away`() {
        people.persons.value = listOf(hans)

        viewModel.connectPersonFolder(hans.meta.id, drive)

        assertEquals(listOf(drive), permissions.held)
        assertEquals(mapOf(hans.meta.id to drive), settings.personFolders.value)
        assertEquals(1, service.requests)
    }

    @Test
    fun `BU-04 BU-06 the screen lists the person folders with their person and the state of each`() {
        people.persons.value = listOf(hans, anna)
        settings.personFolders.value = mapOf(hans.meta.id to drive, anna.meta.id to nextcloud)
        service.folderStates.value = mapOf(
            SyncArea.Person(hans.meta.id) to SyncStatus.Idle,
            SyncArea.Person(anna.meta.id) to SyncStatus.Failed(SyncError.CONNECTION_LOST),
        )

        assertEquals(
            listOf(
                PersonFolderState(anna.meta.id, "Anna", "HiveDirector", SyncStatus.Failed(SyncError.CONNECTION_LOST)),
                PersonFolderState(hans.meta.id, "Hans", "HiveDirector", SyncStatus.Idle),
            ),
            state.personFolders,
        )
    }

    @Test
    fun `BU-05 any active person without a folder can be chosen, and without This is me the screen hints at it`() {
        people.persons.value = listOf(hans, anna, gone)
        settings.personFolders.value = mapOf(hans.meta.id to drive)

        assertEquals(listOf(anna.meta.id), state.connectablePersons.map { it.meta.id })
        assertTrue(state.thisIsMeMissing)

        settings.myPerson.value = hans.meta.id

        assertFalse(state.thisIsMeMissing)
    }

    @Test
    fun `BU-05 a person has one folder only, a new one replaces the old and gives up its permission`() {
        people.persons.value = listOf(hans)
        viewModel.connectPersonFolder(hans.meta.id, drive)

        viewModel.connectPersonFolder(hans.meta.id, nextcloud)

        assertEquals(mapOf(hans.meta.id to nextcloud), settings.personFolders.value)
        assertEquals(listOf(nextcloud), permissions.held)
    }

    @Test
    fun `BU-08 disconnecting a person folder gives up the folder and its permission, and the records stay`() {
        people.persons.value = listOf(hans)
        viewModel.connectPersonFolder(hans.meta.id, drive)

        viewModel.disconnectPersonFolder(hans.meta.id, removeOthers = false)

        assertEquals(emptyMap<UUID, String>(), settings.personFolders.value)
        assertEquals(emptyList<String>(), permissions.held)
        assertEquals(emptyList<UUID?>(), personalRecords.removed)
    }

    @Test
    fun `BU-08 on request the hours and trips of the other persons are removed from this phone too`() {
        people.persons.value = listOf(hans, anna)
        settings.myPerson.value = hans.meta.id
        viewModel.connectPersonFolder(anna.meta.id, nextcloud)

        viewModel.disconnectPersonFolder(anna.meta.id, removeOthers = true)

        assertEquals(listOf<UUID?>(hans.meta.id), personalRecords.removed)
    }

    @Test
    fun `BU-10 connecting the business folder keeps its permission, starts a sync and shows the folder with its state`() {
        viewModel.connectBusinessFolder(nextcloud)
        service.folderStates.value = mapOf(SyncArea.Business to SyncStatus.Failed(SyncError.CONNECTION_LOST))

        assertEquals(nextcloud, settings.businessFolder.value)
        assertEquals(listOf(nextcloud), permissions.held)
        assertEquals(1, service.requests)
        assertEquals(BusinessFolderState("HiveDirector", SyncStatus.Failed(SyncError.CONNECTION_LOST)), state.businessFolder)
    }

    @Test
    fun `BU-14 disconnecting the business folder gives up the folder and its permission and removes the business data from this phone`() {
        viewModel.connectBusinessFolder(nextcloud)

        viewModel.disconnectBusinessFolder()

        assertEquals(null, settings.businessFolder.value)
        assertEquals(emptyList<String>(), permissions.held)
        assertEquals(1, businessRecords.removed)
        assertEquals(null, state.businessFolder)
    }

    private val copyName = "hivedirector-bees (1).json.gz"
    private fun stampOf(text: String) = de.oswaldpitscheider.hivedirector.core.model.sync.Sha256.hex(text.encodeToByteArray())
    private fun merged(vararg copies: Pair<String, String>) {
        settings.syncFolder.value = drive
        settings.lastSyncedFile.value = de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile(
            "x", Instant.parse("2026-11-01T10:00:00Z"), copyStamps = copies.associate { (name, text) -> name to stampOf(text) },
        )
    }

    @Test
    fun `SY-27 the screen counts the conflict copies that were merged and did not change since`() {
        folder.copies[copyName] = "a"
        folder.copies["hivedirector-bees (2).json.gz"] = "b"
        folder.copies["hivedirector-bees (3).json.gz"] = "c"
        merged(copyName to "a", "hivedirector-bees (2).json.gz" to "changed since")

        assertEquals(1, state.mergedCopies)
    }

    @Test
    fun `SY-27 deleting removes the merged copies only and forgets them`() {
        folder.copies[copyName] = "a"
        folder.copies["hivedirector-bees (2).json.gz"] = "b"
        folder.text = "main"
        merged(copyName to "a")

        viewModel.deleteMergedCopies()

        assertEquals(listOf("hivedirector-bees (2).json.gz"), folder.copies.keys.toList())
        assertEquals("main", folder.text)
        assertEquals(0, state.mergedCopies)
        assertEquals(emptyMap<String, String>(), settings.lastSyncedFile.value?.copyStamps)
    }

    @Test
    fun `SY-27 the app deletes nothing on its own`() {
        folder.copies[copyName] = "a"
        merged(copyName to "a")

        assertEquals(1, state.mergedCopies)
        service.requestSync()

        assertEquals(listOf<String>(), folder.deleted)
        assertEquals(setOf(copyName), folder.copies.keys)
    }

    @Test
    fun `SY-27 a copy that cannot be deleted stays listed and the others still go`() {
        folder.copies[copyName] = "a"
        folder.copies["hivedirector-bees (2).json.gz"] = "b"
        folder.undeletable += copyName
        merged(copyName to "a", "hivedirector-bees (2).json.gz" to "b")

        viewModel.deleteMergedCopies()

        assertEquals(setOf(copyName), folder.copies.keys)
        assertEquals(1, state.mergedCopies)
        assertEquals(setOf(copyName), settings.lastSyncedFile.value?.copyStamps?.keys)
    }

    @Test
    fun `SY-29 a database over the backup limit shows the notice, with and without a folder, a smaller one does not`() {
        assertFalse(state.backupNotice)

        databaseSize.size = DatabaseSize.BACKUP_NOTICE_BYTES
        service.status.value = SyncStatus.Running
        service.status.value = SyncStatus.Idle
        assertFalse(state.backupNotice)

        databaseSize.size = DatabaseSize.BACKUP_NOTICE_BYTES + 1
        service.status.value = SyncStatus.Running
        service.status.value = SyncStatus.Idle
        assertTrue(state.backupNotice)
        assertNull(state.folderUri)

        viewModel.choose(drive)
        assertTrue(state.backupNotice)
    }

    @Test
    fun `BU-18 the business folder stays connected and nothing is removed while business records are not synced`() {
        viewModel.connectBusinessFolder(nextcloud)
        businessRecords.unsynced = true

        viewModel.disconnectBusinessFolder()

        assertEquals(nextcloud, settings.businessFolder.value)
        assertEquals(listOf(nextcloud), permissions.held)
        assertEquals(0, businessRecords.removed)
        assertEquals(DisconnectNotice.BusinessNotSynced, viewModel.disconnectNotice.value)
        assertEquals(1, service.exclusiveRuns)
    }

    @Test
    fun `BU-19 the screen says how many records of other persons stayed because they are not synced`() {
        people.persons.value = listOf(hans, anna)
        settings.myPerson.value = hans.meta.id
        viewModel.connectPersonFolder(anna.meta.id, nextcloud)
        personalRecords.unsynced = 2

        viewModel.disconnectPersonFolder(anna.meta.id, removeOthers = true)

        assertEquals(DisconnectNotice.PersonRecordsKept(2), viewModel.disconnectNotice.value)
        assertEquals(1, service.exclusiveRuns)
    }

    @Test
    fun `SY-34 rebuilding a damaged sync file asks the sync to write a new one`() {
        settings.syncFolder.value = drive

        viewModel.rebuildSyncFile()

        assertEquals(1, service.rebuilds)
    }
}
