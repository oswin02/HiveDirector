package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.ATTACHMENT_HASH_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.ATTACHMENT_OWNER_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.ATTACHMENT_TOO_LARGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.ATTACHMENT_TYPE_NOT_ALLOWED
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

// AT-02, AT-03, PH-01, TR-02 and the data model ("Attachment").
class AttachmentInputTest {

    private val inspectionId = UUID(0, 1)
    private val purchaseId = UUID(0, 2)
    private val hash = "0123456789abcdef".repeat(4)
    private val photo = AttachmentInput(
        inspectionId = inspectionId, kind = AttachmentKind.PHOTO, hash = hash, mimeType = Attachment.MIME_JPEG, sizeBytes = 400_000,
    )
    private val receipt = AttachmentInput(
        purchaseId = purchaseId, kind = AttachmentKind.RECEIPT, hash = hash, mimeType = Attachment.MIME_PDF, sizeBytes = 80_000, fileName = " rechnung.pdf ",
    )

    @Test
    fun `AT-02 a photo of an inspection is accepted`() {
        val saved = photo.toEntity(testMeta(), position = 3).valid()

        assertEquals(inspectionId, saved.parentId)
        assertEquals(3, saved.position)
        assertEquals("$hash.jpg", saved.fileKey)
    }

    @Test
    fun `AT-03 a receipt of a purchase may be a PDF, its file name is trimmed`() {
        val saved = receipt.toEntity(testMeta(), position = 0).valid()

        assertEquals(purchaseId, saved.parentId)
        assertEquals("rechnung.pdf", saved.fileName)
        assertEquals("$hash.pdf", saved.fileKey)
    }

    @Test
    fun `a photo belongs to an inspection and a receipt to a purchase, never to both or to none`() {
        photo.copy(inspectionId = null).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_OWNER_INVALID)
        photo.copy(purchaseId = purchaseId).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_OWNER_INVALID)
        photo.copy(inspectionId = null, purchaseId = purchaseId).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_OWNER_INVALID)
        receipt.copy(inspectionId = inspectionId).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_OWNER_INVALID)
    }

    @Test
    fun `AT-04 the hash is 64 lowercase hexadecimal characters`() {
        photo.copy(hash = "abc").toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_HASH_INVALID)
        photo.copy(hash = hash.uppercase()).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_HASH_INVALID)
    }

    @Test
    fun `AT-03 only JPEG and PDF are accepted, and a photo is always a JPEG`() {
        photo.copy(mimeType = "image/png").toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_TYPE_NOT_ALLOWED)
        photo.copy(mimeType = Attachment.MIME_PDF).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_TYPE_NOT_ALLOWED)
        receipt.copy(mimeType = "text/plain").toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_TYPE_NOT_ALLOWED)
    }

    @Test
    fun `AT-03 a PDF may be up to 10 MB`() {
        receipt.copy(sizeBytes = Attachment.MAX_PDF_BYTES).toEntity(testMeta(), 0).valid()
        receipt.copy(sizeBytes = Attachment.MAX_PDF_BYTES + 1).toEntity(testMeta(), 0).assertRejectedWithExactly(ATTACHMENT_TOO_LARGE)
    }

    @org.junit.jupiter.api.Test
    fun `HQ-06 a lab report belongs to exactly one analysis and is an image or a PDF`() {
        val analysis = java.util.UUID.randomUUID()
        val meta = { de.oswaldpitscheider.hivedirector.core.model.testMeta() }
        val report = AttachmentInput(analysisId = analysis, kind = de.oswaldpitscheider.hivedirector.core.model.AttachmentKind.LAB_REPORT, hash = "d".repeat(64), mimeType = "application/pdf", sizeBytes = 10)

        org.junit.jupiter.api.Assertions.assertEquals(analysis, report.toEntity(meta(), 0).valid().analysisId)
        org.junit.jupiter.api.Assertions.assertEquals(analysis, report.copy(mimeType = "image/jpeg").toEntity(meta(), 0).valid().parentId)
        report.copy(analysisId = null).toEntity(meta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        report.copy(purchaseId = analysis).toEntity(meta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_OWNER_INVALID)
        report.copy(mimeType = "image/png").toEntity(meta(), 0).assertRejectedWithExactly(ValidationError.ATTACHMENT_TYPE_NOT_ALLOWED)
    }
}
