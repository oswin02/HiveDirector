package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory attachments with the validation and the limits of the real repository; the owners are not checked. */
class FakeAttachmentRepository : AttachmentRepository {
    val attachments = MutableStateFlow<List<Attachment>>(emptyList())

    override fun observePhotos(inspectionId: UUID): Flow<List<Attachment>> =
        attachments.map { list -> list.filter { it.inspectionId == inspectionId }.sortedBy { it.position } }

    override fun observeReceipts(purchaseId: UUID): Flow<List<Attachment>> =
        attachments.map { list -> list.filter { it.purchaseId == purchaseId }.sortedBy { it.position } }

    override fun observeBookingReceipts(bookingId: UUID): Flow<List<Attachment>> =
        attachments.map { list -> list.filter { it.bookingId == bookingId }.sortedBy { it.position } }

    override fun observeReports(analysisId: UUID): Flow<List<Attachment>> =
        attachments.map { list -> list.filter { it.analysisId == analysisId }.sortedBy { it.position } }

    override fun observeReportCounts(): Flow<Map<UUID, Int>> =
        attachments.map { list -> list.mapNotNull { it.analysisId }.groupingBy { it }.eachCount() }

    override fun observePapers(koerungId: UUID): Flow<List<Attachment>> =
        attachments.map { list -> list.filter { it.koerungId == koerungId }.sortedBy { it.position } }

    override fun observePaperCounts(): Flow<Map<UUID, Int>> =
        attachments.map { list -> list.mapNotNull { it.koerungId }.groupingBy { it }.eachCount() }

    override fun observeReceiptCounts(): Flow<Map<UUID, Int>> =
        attachments.map { list -> list.mapNotNull { it.purchaseId }.groupingBy { it }.eachCount() }

    override fun observePhotoCounts(): Flow<Map<UUID, Int>> =
        attachments.map { list -> list.mapNotNull { it.inspectionId }.groupingBy { it }.eachCount() }

    override fun observeAllLive(): Flow<List<Attachment>> = attachments

    override suspend fun find(id: UUID): Attachment? = attachments.value.find { it.meta.id == id }

    override suspend fun liveFileKeys(): Set<String> = attachments.value.map { it.fileKey }.toSet()

    override suspend fun add(input: AttachmentInput): WriteResult<Attachment> {
        val owner = input.inspectionId ?: input.purchaseId ?: input.analysisId ?: input.bookingId ?: input.koerungId
        val same = attachments.value.filter { (it.inspectionId ?: it.purchaseId ?: it.analysisId ?: it.bookingId ?: it.koerungId) == owner }
        val limit = when (input.kind) {
            AttachmentKind.PHOTO -> Attachment.MAX_PHOTOS_PER_INSPECTION
            AttachmentKind.RECEIPT -> if (input.bookingId != null) Attachment.MAX_RECEIPTS_PER_BOOKING else Attachment.MAX_RECEIPTS_PER_PURCHASE
            AttachmentKind.LAB_REPORT -> Attachment.MAX_REPORTS_PER_ANALYSIS
            AttachmentKind.KOERUNG_PAPER -> Attachment.MAX_PAPERS_PER_KOERUNG
        }
        return when (val validated = input.toEntity(testMeta(), (same.maxOfOrNull { it.position } ?: -1) + 1)) {
            is Validated.Invalid -> WriteResult.Rejected(validated.errors)
            is Validated.Valid ->
                if (same.size >= limit) {
                    WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS))
                } else {
                    attachments.value = attachments.value + validated.value
                    WriteResult.Saved(validated.value)
                }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (attachments.value.none { it.meta.id == id }) return WriteResult.NotFound
        attachments.value = attachments.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
