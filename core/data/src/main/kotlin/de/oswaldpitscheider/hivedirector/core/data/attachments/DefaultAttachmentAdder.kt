package de.oswaldpitscheider.hivedirector.core.data.attachments

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentImport
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportedFile
import de.oswaldpitscheider.hivedirector.core.model.attachment.ImportResult
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject

/** The file first, then the record, so no record ever names a file this phone does not have (AT-01, PH-06). */
class DefaultAttachmentAdder @Inject constructor(
    private val importer: AttachmentImport,
    private val files: AttachmentFiles,
    private val attachments: AttachmentRepository,
    private val settings: SettingsRepository,
    private val lock: de.oswaldpitscheider.hivedirector.core.data.sync.AttachmentLock = de.oswaldpitscheider.hivedirector.core.data.sync.AttachmentLock(),
) : AttachmentAdder {

    override suspend fun add(kind: AttachmentKind, ownerId: UUID, uri: String): AddResult = store(kind, uri) { file ->
        AttachmentInput(
            inspectionId = ownerId.takeIf { kind == AttachmentKind.PHOTO },
            purchaseId = ownerId.takeIf { kind == AttachmentKind.RECEIPT },
            analysisId = ownerId.takeIf { kind == AttachmentKind.LAB_REPORT },
            koerungId = ownerId.takeIf { kind == AttachmentKind.KOERUNG_PAPER },
            kind = kind,
            hash = file.hash,
            mimeType = file.mimeType,
            sizeBytes = file.sizeBytes,
            fileName = file.fileName,
        )
    }

    override suspend fun addBookingReceipt(bookingId: UUID, uri: String): AddResult = store(AttachmentKind.RECEIPT, uri) { file ->
        AttachmentInput(
            bookingId = bookingId,
            kind = AttachmentKind.RECEIPT,
            hash = file.hash,
            mimeType = file.mimeType,
            sizeBytes = file.sizeBytes,
            fileName = file.fileName,
        )
    }

    private suspend fun store(kind: AttachmentKind, uri: String, inputOf: (ImportedFile) -> AttachmentInput): AddResult {
        val file = when (val imported = importer.import(kind, uri)) {
            is ImportResult.Ok -> imported.file
            is ImportResult.Failed -> return AddResult.NotImported(imported.error)
        }
        val key = Attachment.fileKey(file.hash, file.mimeType)
        val alreadyThere = key in files.keys()
        files.put(key, file.bytes)
        return when (val written = attachments.add(inputOf(file))) {
            is WriteResult.Saved -> AddResult.Added(written.value, noSyncHint = noSyncHint())
            is WriteResult.Rejected -> AddResult.Rejected(written.errors).also { if (!alreadyThere) files.delete(key) }
            WriteResult.NotFound -> AddResult.OwnerNotFound.also { if (!alreadyThere) files.delete(key) }
        }
    }

    override suspend fun remove(id: UUID): Boolean {
        val attachment = attachments.find(id) ?: return false
        if (attachments.delete(id) !is WriteResult.Saved) return false
        // With a sync folder the file stays, so the deletion can reach the other phones; a sync run removes it later (AT-08).
        if (settings.syncFolder.first() == null && attachment.fileKey !in attachments.liveFileKeys()) files.delete(attachment.fileKey)
        return true
    }

    /** AT-07: asked once, for the first attachment without a sync folder. */
    private suspend fun noSyncHint(): Boolean {
        if (settings.syncFolder.first() != null || settings.attachmentHintSeen.first()) return false
        settings.setAttachmentHintSeen()
        return true
    }
}
