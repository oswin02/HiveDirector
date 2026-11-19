package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomAttachmentRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : AttachmentRepository {
    private val attachments = db.attachmentDao()

    override fun observePhotos(inspectionId: UUID): Flow<List<Attachment>> =
        attachments.observePhotos(inspectionId).map { rows -> rows.map { it.toDomain() } }

    override fun observeReceipts(purchaseId: UUID): Flow<List<Attachment>> =
        attachments.observeReceipts(purchaseId).map { rows -> rows.map { it.toDomain() } }

    override fun observeBookingReceipts(bookingId: UUID): Flow<List<Attachment>> =
        attachments.observeBookingReceipts(bookingId).map { rows -> rows.map { it.toDomain() } }

    override fun observeReports(analysisId: UUID): Flow<List<Attachment>> =
        attachments.observeReports(analysisId).map { rows -> rows.map { it.toDomain() } }

    override fun observeReportCounts(): Flow<Map<UUID, Int>> = attachments.observeReportCounts()

    override fun observePapers(koerungId: UUID): Flow<List<Attachment>> =
        attachments.observePapers(koerungId).map { rows -> rows.map { it.toDomain() } }

    override fun observePaperCounts(): Flow<Map<UUID, Int>> = attachments.observePaperCounts()

    override fun observeReceiptCounts(): Flow<Map<UUID, Int>> = attachments.observeReceiptCounts()

    override fun observePhotoCounts(): Flow<Map<UUID, Int>> = attachments.observePhotoCounts()

    /** AT-10: every live attachment, the files of which this device keeps or still has to load. */
    override fun observeAllLive(): Flow<List<Attachment>> = attachments.observeAllLive().map { rows -> rows.map { it.toDomain() } }

    override suspend fun find(id: UUID): Attachment? = attachments.findLive(id)?.toDomain()

    override suspend fun liveFileKeys(): Set<String> = attachments.allIncludingDeleted().filter { it.meta.deletedAt == null }.map { it.toDomain().fileKey }.toSet()

    override suspend fun add(input: AttachmentInput): WriteResult<Attachment> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val ownerId = input.inspectionId ?: input.purchaseId ?: input.analysisId ?: input.bookingId ?: input.koerungId
            // The owner must be there; a photo of a deleted inspection is not saved (hard reference, ADR 0010).
            val ownerLive = when (input.kind) {
                AttachmentKind.PHOTO -> input.inspectionId?.let { db.inspectionDao().findLive(it) } != null
                AttachmentKind.RECEIPT ->
                    (input.purchaseId?.let { db.medicinePurchaseDao().findLive(it) } ?: input.bookingId?.let { db.bookingDao().findLive(it) }) != null
                AttachmentKind.LAB_REPORT -> input.analysisId?.let { db.harvestAnalysisDao().findLive(it) } != null
                AttachmentKind.KOERUNG_PAPER -> input.koerungId?.let { db.koerungResultDao().findLive(it) } != null
            }
            if (ownerId != null && !ownerLive) return@withTransaction WriteResult.NotFound
            val count = when {
                input.inspectionId != null -> attachments.countOfInspection(input.inspectionId!!)
                input.purchaseId != null -> attachments.countOfPurchase(input.purchaseId!!)
                input.analysisId != null -> attachments.countOfAnalysis(input.analysisId!!)
                input.bookingId != null -> attachments.countOfBooking(input.bookingId!!)
                input.koerungId != null -> attachments.countOfKoerung(input.koerungId!!)
                else -> 0
            }
            val limit = when (input.kind) {
                AttachmentKind.PHOTO -> Attachment.MAX_PHOTOS_PER_INSPECTION
                AttachmentKind.RECEIPT -> if (input.bookingId != null) Attachment.MAX_RECEIPTS_PER_BOOKING else Attachment.MAX_RECEIPTS_PER_PURCHASE
                AttachmentKind.LAB_REPORT -> Attachment.MAX_REPORTS_PER_ANALYSIS
                AttachmentKind.KOERUNG_PAPER -> Attachment.MAX_PAPERS_PER_KOERUNG
            }
            val position = ownerId?.let { attachments.nextPosition(it) } ?: 0
            when (val validated = input.toEntity(stamp.newMeta(ids), position)) {
                is Validated.Invalid -> WriteResult.Rejected(validated.errors)
                is Validated.Valid ->
                    if (count >= limit) {
                        WriteResult.Rejected(setOf(ValidationError.TOO_MANY_ATTACHMENTS))
                    } else {
                        attachments.insert(validated.value.toEntity(syncedVersion = null))
                        WriteResult.Saved(validated.value)
                    }
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = attachments.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val attachment = row.toDomain()
            attachments.update(attachment.copy(meta = stamp.delete(attachment.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
