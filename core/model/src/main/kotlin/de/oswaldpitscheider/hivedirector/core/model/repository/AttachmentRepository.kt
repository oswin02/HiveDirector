package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.validation.AttachmentInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The photos and receipts (AT-01 to AT-12, ADR 0069). Reads return live records only. */
interface AttachmentRepository {
    /** The photos of an inspection in the order they were added (PH-04). */
    fun observePhotos(inspectionId: UUID): Flow<List<Attachment>>

    /** The receipts of a purchase in the order they were added. */
    fun observeReceipts(purchaseId: UUID): Flow<List<Attachment>>

    /** MO-05: the receipts of a booking in the order they were added. */
    fun observeBookingReceipts(bookingId: UUID): Flow<List<Attachment>>

    /** The lab reports of an analysis in the order they were added (HQ-06). */
    fun observeReports(analysisId: UUID): Flow<List<Attachment>>

    /** How many live lab reports each analysis has; analyses without are missing. */
    fun observeReportCounts(): Flow<Map<UUID, Int>>

    /** The papers of the Körstelle of a Körung result in the order they were added (KO-05). */
    fun observePapers(koerungId: UUID): Flow<List<Attachment>>

    /** How many live papers each Körung result has; results without are missing. */
    fun observePaperCounts(): Flow<Map<UUID, Int>>

    /** TR-04: how many live receipts each purchase has; purchases without are missing. */
    fun observeReceiptCounts(): Flow<Map<UUID, Int>>

    /** How many live photos each inspection has; inspections without are missing (PH-05). */
    fun observePhotoCounts(): Flow<Map<UUID, Int>>

    /** Every live attachment, e.g. the receipts of a year for the register PDF (TR-05). */
    fun observeAllLive(): Flow<List<Attachment>>

    /** A live attachment by its id, or null. */
    suspend fun find(id: UUID): Attachment?

    /** The file keys of all live attachments (AT-08). */
    suspend fun liveFileKeys(): Set<String>

    /** Adds the attachment at the end. Rejects an 11th photo of an inspection, a 6th receipt of a purchase and a 4th lab report of an analysis (PH-01, TR-02, HQ-06). */
    suspend fun add(input: AttachmentInput): WriteResult<Attachment>

    /** AT-08: deletes the record; the file stays until no record refers to it. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
