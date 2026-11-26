package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFolder
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSyncService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

// AT-10: the status of the attachments on this device.
@RunWith(AndroidJUnit4::class)
class RoomAttachmentOverviewTest : DatabaseTest() {

    private val files = FakeAttachmentFiles()
    private val service = FakeSyncService()
    private val repository by lazy { RoomAttachmentRepository(db, clock, ids, devices) }
    private val overview by lazy { RoomAttachmentOverview(repository, AttachmentSync(files, FakeAttachmentFolder(), clock, FakeErrorLog()), service, FakeSettingsRepository(), clock) }

    private suspend fun photo(content: String, store: Boolean): Attachment {
        val colony = (RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }).create(ColonyInput("Linde"), null) as WriteResult.Saved).value
        val inspection = (RoomInspectionRepository(db, clock, ids, devices, { ZoneOffset.UTC }).create(InspectionInput(colony.meta.id, LocalDate.of(2026, 6, 1))) as WriteResult.Saved).value
        val bytes = content.encodeToByteArray()
        val input = AttachmentInput(inspectionId = inspection.meta.id, kind = AttachmentKind.PHOTO, hash = "%064x".format(content.hashCode()), mimeType = Attachment.MIME_JPEG, sizeBytes = bytes.size)
        if (store) files.put(input.hash + ".jpg", bytes)
        return (repository.add(input) as WriteResult.Saved).value
    }

    @Test
    fun `AT-10 without attachments the status is empty`() = runTest {
        assertEquals(AttachmentStatus.NONE, overview.status.first())
    }

    @Test
    fun `AT-10 the status counts the attachments, their space and the files still to load`() = runTest {
        photo("one", store = true)
        photo("two", store = false)

        assertEquals(AttachmentStatus(count = 2, bytes = 3, toLoad = 1, damaged = 0), overview.status.first())
    }

    @Test
    fun `AT-10 a file that has arrived is no longer counted as still to load`() = runTest {
        photo("one", store = false)
        assertEquals(1, overview.status.first().toLoad)

        files.put("%064x".format("one".hashCode()) + ".jpg", "one".encodeToByteArray())

        assertEquals(AttachmentStatus(count = 1, bytes = 3, toLoad = 0, damaged = 0), overview.status.first())
    }
}
