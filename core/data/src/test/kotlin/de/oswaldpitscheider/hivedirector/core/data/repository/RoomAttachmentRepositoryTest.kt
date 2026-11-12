package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.db.MedicinePurchaseEntity
import de.oswaldpitscheider.hivedirector.core.data.db.MetaColumns
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// AT-08, AT-09, PH-01, PH-04, PH-05 and TR-02 against the database.
@RunWith(AndroidJUnit4::class)
class RoomAttachmentRepositoryTest : DatabaseTest() {

    private val attachments by lazy { RoomAttachmentRepository(db, clock, ids, devices) }
    private val inspections by lazy { RoomInspectionRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private suspend fun colony(): Colony = (colonies.create(ColonyInput("Linde"), null) as WriteResult.Saved).value

    private suspend fun inspection(colony: Colony): Inspection =
        (inspections.create(InspectionInput(colony.meta.id, LocalDate.of(2026, 6, 1))) as WriteResult.Saved).value

    private var hashes = 0

    private fun photo(inspection: Inspection) = AttachmentInput(
        inspectionId = inspection.meta.id, kind = AttachmentKind.PHOTO, hash = "%064x".format(++hashes), mimeType = Attachment.MIME_JPEG, sizeBytes = 400_000,
    )

    private suspend fun addPhoto(inspection: Inspection): Attachment = (attachments.add(photo(inspection)) as WriteResult.Saved).value

    private fun purchase(): UUID {
        val id = UUID.randomUUID()
        runBlockingInsert(id)
        return id
    }

    private fun runBlockingInsert(id: UUID) = kotlinx.coroutines.runBlocking {
        db.medicinePurchaseDao().insert(
            MedicinePurchaseEntity(MetaColumns(id, 1, now, device, null, null), "Oxalsäure", null, null, LocalDate.of(2026, 6, 1), null, null, null),
        )
    }

    @Test
    fun `PH-04 photos are added at the end and listed in the order they were added`() = runTest {
        val inspection = inspection(colony())

        val first = addPhoto(inspection)
        val second = addPhoto(inspection)
        val third = addPhoto(inspection)

        assertEquals(listOf(0, 1, 2), listOf(first, second, third).map { it.position })
        assertEquals(listOf(first, second, third).map { it.meta.id }, attachments.observePhotos(inspection.meta.id).first().map { it.meta.id })
    }

    @Test
    fun `PH-01 an eleventh photo of an inspection is rejected`() = runTest {
        val inspection = inspection(colony())
        repeat(Attachment.MAX_PHOTOS_PER_INSPECTION) { addPhoto(inspection) }

        assertEquals(WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), attachments.add(photo(inspection)))
        assertEquals(10, attachments.observePhotos(inspection.meta.id).first().size)
    }

    @Test
    fun `TR-02 a sixth receipt of a purchase is rejected`() = runTest {
        val purchaseId = purchase()
        val receipt = { n: Int ->
            AttachmentInput(purchaseId = purchaseId, kind = AttachmentKind.RECEIPT, hash = "%064x".format(100 + n), mimeType = Attachment.MIME_PDF, sizeBytes = 1_000)
        }
        repeat(Attachment.MAX_RECEIPTS_PER_PURCHASE) { assertTrue(attachments.add(receipt(it)) is WriteResult.Saved) }

        assertEquals(WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS)), attachments.add(receipt(9)))
        assertEquals(5, attachments.observeReceipts(purchaseId).first().size)
    }

    @Test
    fun `a photo of an unknown or deleted inspection is not saved`() = runTest {
        val inspection = inspection(colony())
        inspections.delete(inspection.meta.id)

        assertEquals(WriteResult.NotFound, attachments.add(photo(inspection)))
        assertEquals(WriteResult.NotFound, attachments.add(photo(inspection).copy(inspectionId = UUID.randomUUID())))
    }

    @Test
    fun `AT-08 a removed photo is hidden, the others keep their order`() = runTest {
        val inspection = inspection(colony())
        val first = addPhoto(inspection)
        val second = addPhoto(inspection)

        assertEquals(WriteResult.Saved(Unit), attachments.delete(first.meta.id))

        assertEquals(listOf(second.meta.id), attachments.observePhotos(inspection.meta.id).first().map { it.meta.id })
        assertEquals(WriteResult.NotFound, attachments.delete(first.meta.id))
    }

    @Test
    fun `AT-09 deleting an inspection deletes its photos with it, with the same time`() = runTest {
        val inspection = inspection(colony())
        addPhoto(inspection)
        later()

        inspections.delete(inspection.meta.id)

        assertTrue(attachments.observePhotos(inspection.meta.id).first().isEmpty())
        val rows = db.attachmentDao().allIncludingDeleted()
        assertEquals(1, rows.size)
        assertEquals(now, rows.single().meta.deletedAt)
    }

    @Test
    fun `AT-09 deleting a colony deletes the photos of its inspections`() = runTest {
        val colony = colony()
        val inspection = inspection(colony)
        addPhoto(inspection)
        later()

        colonies.delete(colony.meta.id)

        assertTrue(attachments.observePhotos(inspection.meta.id).first().isEmpty())
        assertEquals(now, db.attachmentDao().allIncludingDeleted().single().meta.deletedAt)
    }

    @Test
    fun `PH-05 the photos of each inspection are counted`() = runTest {
        val colony = colony()
        val one = inspection(colony)
        val two = inspection(colony)
        inspection(colony)
        addPhoto(one)
        addPhoto(two)
        val removed = addPhoto(two)
        attachments.delete(removed.meta.id)

        assertEquals(mapOf(one.meta.id to 1, two.meta.id to 1), attachments.observePhotoCounts().first())
    }

    @Test
    fun `TR-04 the receipts of each purchase are counted`() = runTest {
        val first = purchase()
        val second = purchase()
        listOf(first, first, second).forEachIndexed { n, owner ->
            attachments.add(AttachmentInput(purchaseId = owner, kind = AttachmentKind.RECEIPT, hash = "%064x".format(200 + n), mimeType = Attachment.MIME_PDF, sizeBytes = 1))
        }

        assertEquals(mapOf(first to 2, second to 1), attachments.observeReceiptCounts().first())
    }
}
