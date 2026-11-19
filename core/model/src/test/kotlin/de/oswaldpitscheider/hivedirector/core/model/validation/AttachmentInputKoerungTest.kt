package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

// KO-05: the paper of the Körstelle belongs to a Körung result.
class AttachmentInputKoerungTest {

    private val result = UUID(0, 9)
    private val hash = "b".repeat(64)

    private fun paper(koerungId: UUID? = result, mime: String = Attachment.MIME_PDF, size: Int = 1_000) =
        AttachmentInput(koerungId = koerungId, kind = AttachmentKind.KOERUNG_PAPER, hash = hash, mimeType = mime, sizeBytes = size)

    @Test
    fun `KO-05 a paper is an image or a PDF and names the result`() {
        val saved = paper().toEntity(testMeta(), position = 0).valid()
        assertEquals(result, saved.koerungId)
        assertEquals(result, saved.parentId)
        paper(mime = Attachment.MIME_JPEG).toEntity(testMeta(), 1).valid()
    }

    @Test
    fun `KO-05 a paper belongs to a result and to nothing else`() {
        paper(koerungId = null).toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        AttachmentInput(koerungId = result, analysisId = UUID(0, 1), kind = AttachmentKind.KOERUNG_PAPER, hash = hash, mimeType = Attachment.MIME_PDF, sizeBytes = 1)
            .toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
    }

    @Test
    fun `KO-05 a photo, a receipt and a lab report do not name a result`() {
        AttachmentInput(inspectionId = UUID(0, 1), koerungId = result, kind = AttachmentKind.PHOTO, hash = hash, mimeType = Attachment.MIME_JPEG, sizeBytes = 1)
            .toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        AttachmentInput(purchaseId = UUID(0, 1), koerungId = result, kind = AttachmentKind.RECEIPT, hash = hash, mimeType = Attachment.MIME_PDF, sizeBytes = 1)
            .toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        AttachmentInput(analysisId = UUID(0, 1), koerungId = result, kind = AttachmentKind.LAB_REPORT, hash = hash, mimeType = Attachment.MIME_PDF, sizeBytes = 1)
            .toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
    }

    @Test
    fun `KO-05 a PDF of more than 10 MB is refused for a paper too`() {
        paper(size = Attachment.MAX_PDF_BYTES + 1).toEntity(testMeta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_TOO_LARGE)
    }
}
