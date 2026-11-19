package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** AT-01 to AT-12, ADR 0069: a photo or a receipt. The content is a file next to the sync file, named by [hash]. */
data class Attachment(
    override val meta: RecordMeta,
    /** Hard reference: the inspection a photo belongs to. Exactly one of [inspectionId] and [purchaseId] is set. */
    val inspectionId: UUID?,
    /** Hard reference: the medicine purchase a receipt belongs to. */
    val purchaseId: UUID?,
    val kind: AttachmentKind,
    /** SHA-256 of the file, 64 lowercase hexadecimal characters. */
    val hash: String,
    /** [MIME_JPEG] or [MIME_PDF]. */
    val mimeType: String,
    val sizeBytes: Int,
    /** Name of the chosen file, for PDFs in the register (TR-05). */
    val fileName: String?,
    /** Order within the inspection or purchase. */
    val position: Int,
    /** HQ-06: hard reference to the honey analysis a lab report belongs to. */
    val analysisId: UUID? = null,
    /** MO-05: hard reference to the booking a receipt belongs to; such an attachment lives in the business file (ADR 0076). */
    val bookingId: UUID? = null,
    /** KO-05: hard reference to the Körung result a paper of the Körstelle belongs to. */
    val koerungId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = inspectionId ?: purchaseId ?: analysisId ?: bookingId ?: koerungId

    /** The file in the folder `attachments`, next to the sync file (AT-04). */
    val fileKey: String get() = fileKey(hash, mimeType)

    companion object {
        const val MIME_JPEG = "image/jpeg"
        const val MIME_PDF = "application/pdf"
        const val MAX_PHOTOS_PER_INSPECTION = 10
        const val MAX_RECEIPTS_PER_PURCHASE = 5
        const val MAX_REPORTS_PER_ANALYSIS = 3
        const val MAX_RECEIPTS_PER_BOOKING = 5
        const val MAX_PAPERS_PER_KOERUNG = 3
        const val MAX_PDF_BYTES = 10 * 1024 * 1024
        const val PHOTO_LONG_SIDE_PX = 1600
        const val RECEIPT_LONG_SIDE_PX = 2000

        /** `<hash>.jpg` or `<hash>.pdf`. */
        fun fileKey(hash: String, mimeType: String): String = hash + if (mimeType == MIME_PDF) ".pdf" else ".jpg"
    }
}

enum class AttachmentKind(val code: String) {
    PHOTO("PHOTO"),
    RECEIPT("RECEIPT"),
    /** HQ-06: a lab report of a honey analysis. */
    LAB_REPORT("LAB_REPORT"),

    /** KO-05: the paper of the Körstelle of a Körung result. */
    KOERUNG_PAPER("KOERUNG_PAPER"),
    ;

    companion object {
        fun fromCode(code: String): AttachmentKind? = entries.firstOrNull { it.code == code }
    }
}
