package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.util.UUID

/**
 * Values of an [Attachment] after the file has been shrunk and hashed (AT-02, AT-03). The limit of photos per inspection
 * and receipts per purchase is checked by the repository, which knows the others.
 */
data class AttachmentInput(
    val inspectionId: UUID? = null,
    val purchaseId: UUID? = null,
    /** HQ-06: the analysis a lab report belongs to. */
    val analysisId: UUID? = null,
    /** MO-05: the booking a receipt belongs to; a receipt belongs to a purchase or to a booking. */
    val bookingId: UUID? = null,
    /** KO-05: the Körung result a paper of the Körstelle belongs to. */
    val koerungId: UUID? = null,
    val kind: AttachmentKind,
    val hash: String,
    val mimeType: String,
    val sizeBytes: Int,
    val fileName: String? = null,
) {
    fun toEntity(meta: RecordMeta, position: Int): Validated<Attachment> = validate {
        val ownerOk = when (kind) {
            AttachmentKind.PHOTO -> inspectionId != null && purchaseId == null && analysisId == null && bookingId == null && koerungId == null
            AttachmentKind.RECEIPT -> (purchaseId != null) != (bookingId != null) && inspectionId == null && analysisId == null && koerungId == null
            AttachmentKind.LAB_REPORT -> analysisId != null && inspectionId == null && purchaseId == null && bookingId == null && koerungId == null
            AttachmentKind.KOERUNG_PAPER -> koerungId != null && inspectionId == null && purchaseId == null && analysisId == null && bookingId == null
        }
        check(ownerOk, ValidationError.ATTACHMENT_OWNER_INVALID)
        check(HASH.matches(hash), ValidationError.ATTACHMENT_HASH_INVALID)
        val typeOk = when (kind) {
            AttachmentKind.PHOTO -> mimeType == Attachment.MIME_JPEG
            AttachmentKind.RECEIPT, AttachmentKind.LAB_REPORT, AttachmentKind.KOERUNG_PAPER -> mimeType == Attachment.MIME_JPEG || mimeType == Attachment.MIME_PDF
        }
        check(typeOk, ValidationError.ATTACHMENT_TYPE_NOT_ALLOWED)
        check(mimeType != Attachment.MIME_PDF || sizeBytes <= Attachment.MAX_PDF_BYTES, ValidationError.ATTACHMENT_TOO_LARGE)
        thenBuild {
            Attachment(
                meta = meta,
                inspectionId = inspectionId,
                purchaseId = purchaseId,
                kind = kind,
                hash = hash,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                fileName = normalizeText(fileName),
                position = position,
                analysisId = analysisId,
                bookingId = bookingId,
                koerungId = koerungId,
            )
        }
    }

    private companion object {
        val HASH = Regex("[0-9a-f]{64}")
    }
}
