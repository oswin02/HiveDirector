package de.oswaldpitscheider.hivedirector.core.data.attachments

import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomBookingRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomAttachmentRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentImport
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportedFile
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeAttachmentFiles
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// PH-01, PH-06, AT-01, AT-03, AT-07: a photo or a receipt becomes a file and a record.
@RunWith(AndroidJUnit4::class)
class AttachmentAdderTest : DatabaseTest() {

    private val files = FakeAttachmentFiles()
    private val settings = FakeSettingsRepository()
    private val repository by lazy { RoomAttachmentRepository(db, clock, ids, devices) }

    /** Gives a file per address; the content is the address, so every address is another file. */
    private var failure: ImportError? = null
    private val importer = AttachmentImport { _, uri ->
        failure?.let { return@AttachmentImport ImportResult.Failed(it) }
        val bytes = uri.encodeToByteArray()
        ImportResult.Ok(ImportedFile(bytes, Sha256.hex(bytes), Attachment.MIME_JPEG, bytes.size, null))
    }
    private val adder by lazy { DefaultAttachmentAdder(importer, files, repository, settings) }

    private suspend fun inspection(): Inspection {
        val colony = (RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }).create(ColonyInput("Linde"), null) as WriteResult.Saved).value
        return (RoomInspectionRepository(db, clock, ids, devices, { ZoneOffset.UTC }).create(InspectionInput(colony.meta.id, LocalDate.of(2026, 6, 1))) as WriteResult.Saved).value
    }

    @Test
    fun `PH-01 PH-06 a photo is stored as file and record, without a sync`() = runTest {
        val inspection = inspection()

        val added = adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/1") as AddResult.Added

        assertEquals(setOf(added.attachment.fileKey), files.keys())
        assertEquals(inspection.meta.id, added.attachment.inspectionId)
        assertEquals(listOf(added.attachment.meta.id), repository.observePhotos(inspection.meta.id).first().map { it.meta.id })
    }

    @Test
    fun `MO-05 a receipt of a booking is stored as file and record, and the sixth is rejected without leaving a file`() = runTest {
        val booking = (RoomBookingRepository(db, clock, ids, devices) { ZoneOffset.UTC }
            .create(BookingInput(BookingType.EXPENSE, LocalDate.of(2026, 6, 1), BookingCategory.MATERIAL, null, 12_000)) as WriteResult.Saved).value

        val added = adder.addBookingReceipt(booking.meta.id, "content://camera/1") as AddResult.Added
        repeat(Attachment.MAX_RECEIPTS_PER_BOOKING - 1) { adder.addBookingReceipt(booking.meta.id, "content://camera/more$it") }
        val sixth = adder.addBookingReceipt(booking.meta.id, "content://camera/six")

        assertEquals(booking.meta.id, added.attachment.bookingId)
        assertEquals(AttachmentKind.RECEIPT, added.attachment.kind)
        assertEquals(AddResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), sixth)
        assertEquals(5, files.keys().size)
        assertEquals(AddResult.OwnerNotFound, adder.addBookingReceipt(UUID(0, 999), "content://camera/x"))
    }

    @Test
    fun `AT-07 the first attachment without a sync folder says the photos are lost with the phone, once`() = runTest {
        val inspection = inspection()

        val first = adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/1") as AddResult.Added
        val second = adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/2") as AddResult.Added

        assertTrue(first.noSyncHint)
        assertFalse(second.noSyncHint)
        assertTrue(settings.attachmentHintSeen.value)
    }

    @Test
    fun `AT-07 with a sync folder there is no hint`() = runTest {
        settings.syncFolder.value = "content://folder"

        val added = adder.add(AttachmentKind.PHOTO, inspection().meta.id, "content://camera/1") as AddResult.Added

        assertFalse(added.noSyncHint)
    }

    @Test
    fun `PH-01 an eleventh photo is rejected and leaves no file behind`() = runTest {
        val inspection = inspection()
        repeat(Attachment.MAX_PHOTOS_PER_INSPECTION) { adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/$it") }

        val result = adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/eleven")

        assertEquals(AddResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), result)
        assertEquals(10, files.keys().size)
    }

    @Test
    fun `AT-01 the same picture added twice shares one file, and a rejected second copy does not remove it`() = runTest {
        val inspection = inspection()
        val first = adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/same") as AddResult.Added
        repeat(Attachment.MAX_PHOTOS_PER_INSPECTION - 1) { adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/other$it") }

        adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/same")

        assertTrue(first.attachment.fileKey in files.keys())
    }

    @Test
    fun `AT-03 a file that cannot be used is reported and nothing is stored`() = runTest {
        failure = ImportError.UNSUPPORTED_TYPE

        val result = adder.add(AttachmentKind.PHOTO, inspection().meta.id, "content://camera/1")

        assertEquals(AddResult.NotImported(ImportError.UNSUPPORTED_TYPE), result)
        assertTrue(files.keys().isEmpty())
        assertFalse(settings.attachmentHintSeen.value)
    }

    @Test
    fun `a photo of an inspection that is gone is not stored`() = runTest {
        val result = adder.add(AttachmentKind.PHOTO, UUID.randomUUID(), "content://camera/1")

        assertEquals(AddResult.OwnerNotFound, result)
        assertTrue(files.keys().isEmpty())
    }

    @Test
    fun `AT-08 a removed photo is gone and, without a sync folder, so is its file`() = runTest {
        val inspection = inspection()
        val photo = (adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/1") as AddResult.Added).attachment

        assertTrue(adder.remove(photo.meta.id))

        assertTrue(repository.observePhotos(inspection.meta.id).first().isEmpty())
        assertTrue(files.keys().isEmpty())
    }

    @Test
    fun `AT-08 a file that another photo still uses stays`() = runTest {
        val inspection = inspection()
        val first = (adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/same") as AddResult.Added).attachment
        val second = (adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/same") as AddResult.Added).attachment

        adder.remove(first.meta.id)
        assertEquals(setOf(second.fileKey), files.keys())

        adder.remove(second.meta.id)
        assertTrue(files.keys().isEmpty())
    }

    @Test
    fun `AT-08 with a sync folder the file stays until a sync run removes it, since the deletion must reach the other phones`() = runTest {
        settings.syncFolder.value = "content://folder"
        val inspection = inspection()
        val photo = (adder.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/1") as AddResult.Added).attachment

        assertTrue(adder.remove(photo.meta.id))

        assertEquals(setOf(photo.fileKey), files.keys())
    }

    @Test
    fun `AT-08 removing an unknown photo changes nothing`() = runTest {
        assertFalse(adder.remove(UUID.randomUUID()))
    }

    @Test
    fun `AT-16 adding a photo waits while the cleanup of a sync runs`() = runTest {
        val inspection = inspection()
        val lock = de.oswaldpitscheider.hivedirector.core.data.sync.AttachmentLock()
        val guarded = DefaultAttachmentAdder(importer, files, repository, settings, lock)
        val release = kotlinx.coroutines.CompletableDeferred<Unit>()
        val cleanup = launch { lock.withLock { release.await() } }
        kotlinx.coroutines.yield()

        val adding = async { guarded.add(AttachmentKind.PHOTO, inspection.meta.id, "content://camera/1") }
        kotlinx.coroutines.yield()

        assertTrue(files.keys().isEmpty())
        release.complete(Unit)
        cleanup.join()
        assertTrue(adding.await() is AddResult.Added)
        assertEquals(1, files.keys().size)
    }
}
