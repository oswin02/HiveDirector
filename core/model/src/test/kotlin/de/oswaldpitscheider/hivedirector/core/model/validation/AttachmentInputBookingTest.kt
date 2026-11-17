package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

// MO-05: a receipt belongs to a booking as it belongs to a medicine purchase.
class AttachmentInputBookingTest {

    private val booking = UUID(0, 7)
    private val hash = "a".repeat(64)

    private fun receipt(bookingId: UUID? = booking, purchaseId: UUID? = null, mime: String = Attachment.MIME_JPEG, size: Int = 1_000) =
        AttachmentInput(purchaseId = purchaseId, bookingId = bookingId, kind = AttachmentKind.RECEIPT, hash = hash, mimeType = mime, sizeBytes = size)

    @Test
    fun `MO-05 a receipt of a booking is a photo or a PDF and names the booking`() {
        val saved = receipt().toEntity(testMeta(), position = 0).valid()
        assertEquals(booking, saved.bookingId)
        assertEquals(booking, saved.parentId)
        receipt(mime = Attachment.MIME_PDF).toEntity(testMeta(), 1).valid()
    }

    @Test
    fun `MO-05 a receipt belongs to a purchase or to a booking, never to both or to none`() {
        receipt(purchaseId = UUID(0, 8)).toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        receipt(bookingId = null).toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
    }

    @Test
    fun `MO-05 a photo of an inspection or a lab report does not name a booking`() {
        AttachmentInput(inspectionId = UUID(0, 1), bookingId = booking, kind = AttachmentKind.PHOTO, hash = hash, mimeType = Attachment.MIME_JPEG, sizeBytes = 1)
            .toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        AttachmentInput(analysisId = UUID(0, 1), bookingId = booking, kind = AttachmentKind.LAB_REPORT, hash = hash, mimeType = Attachment.MIME_PDF, sizeBytes = 1)
            .toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
    }

    @Test
    fun `MO-05 a PDF of more than 10 MB is refused for a booking too`() {
        receipt(mime = Attachment.MIME_PDF, size = Attachment.MAX_PDF_BYTES + 1).toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_TOO_LARGE)
    }
}
