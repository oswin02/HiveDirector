package de.oswaldpitscheider.hivedirector.feature.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordKind
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordSubject
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncError
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncStatus
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentOverview
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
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
    private val permissions = object : FolderPermissions {
        val held = mutableListOf<String>()
        override fun persist(uri: String) {
            held += uri
        }
        override fun release(uri: String) {
            held -= uri
        }
    }
    private val viewModel by lazy { SyncViewModel(settings, service, folder, permissions, attachments) }
    private val state get() = viewModel.state.value

    private val drive = "content://com.google.android.apps.docs.storage/tree/acc%3D1%3Bdoc%3Dencoded%3DHiveDirector"
    private val nextcloud = "content://com.nextcloud.client.documents/tree/bienen"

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
}
