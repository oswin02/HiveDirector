package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportError
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.Sha256
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import java.util.UUID

/**
 * Adds attachments to a [FakeAttachmentRepository] and their files to [files]; the content of a file is its address, so
 * every address is another file. [hintFor] is the number of the first attachment that brings the hint of AT-07.
 */
class FakeAttachmentAdder(
    val repository: FakeAttachmentRepository = FakeAttachmentRepository(),
    val files: FakeAttachmentFiles = FakeAttachmentFiles(),
) : AttachmentAdder {
    /** The addresses that were added, in order. */
    val added = mutableListOf<String>()

    /** Set to make the next adds fail as a file that cannot be used. */
    var failure: ImportError? = null

    /** True until the first attachment is added (AT-07). */
    var hintPending = false

    override suspend fun add(kind: AttachmentKind, ownerId: UUID, uri: String): AddResult = store(kind, uri) { hash, size ->
        AttachmentInput(
            inspectionId = ownerId.takeIf { kind == AttachmentKind.PHOTO }, purchaseId = ownerId.takeIf { kind == AttachmentKind.RECEIPT },
            analysisId = ownerId.takeIf { kind == AttachmentKind.LAB_REPORT },
            koerungId = ownerId.takeIf { kind == AttachmentKind.KOERUNG_PAPER },
            kind = kind, hash = hash, mimeType = Attachment.MIME_JPEG, sizeBytes = size,
        )
    }

    override suspend fun addBookingReceipt(bookingId: UUID, uri: String): AddResult = store(AttachmentKind.RECEIPT, uri) { hash, size ->
        AttachmentInput(bookingId = bookingId, kind = AttachmentKind.RECEIPT, hash = hash, mimeType = Attachment.MIME_JPEG, sizeBytes = size)
    }

    private suspend fun store(kind: AttachmentKind, uri: String, inputOf: (hash: String, size: Int) -> AttachmentInput): AddResult {
        failure?.let { return AddResult.NotImported(it) }
        val bytes = uri.encodeToByteArray()
        val hash = Sha256.hex(bytes)
        val input = inputOf(hash, bytes.size)
        // The file first, as the real adder does, so a record never names a file that is not there.
        val key = Attachment.fileKey(hash, Attachment.MIME_JPEG)
        val alreadyThere = key in files.keys()
        files.put(key, bytes)
        return when (val result = repository.add(input)) {
            is WriteResult.Saved -> {
                added += uri
                AddResult.Added(result.value, noSyncHint = hintPending.also { hintPending = false })
            }
            is WriteResult.Rejected -> AddResult.Rejected(result.errors).also { if (!alreadyThere) files.delete(key) }
            WriteResult.NotFound -> AddResult.OwnerNotFound.also { if (!alreadyThere) files.delete(key) }
        }
    }

    override suspend fun remove(id: UUID): Boolean {
        val attachment = repository.find(id) ?: return false
        repository.delete(id)
        if (attachment.fileKey !in repository.liveFileKeys()) files.delete(attachment.fileKey)
        return true
    }
}
