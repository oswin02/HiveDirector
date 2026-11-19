package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.MapColumn
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** AT-01: the photos and receipts. */
@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachment WHERE inspectionId = :inspectionId AND " + VISIBLE_ATTACHMENT + " ORDER BY position, updatedAt")
    fun observePhotos(inspectionId: UUID): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachment WHERE purchaseId = :purchaseId AND " + VISIBLE_ATTACHMENT + " ORDER BY position, updatedAt")
    fun observeReceipts(purchaseId: UUID): Flow<List<AttachmentEntity>>

    /** MO-05: the receipts of a booking. */
    @Query("SELECT * FROM attachment WHERE bookingId = :bookingId AND " + VISIBLE_ATTACHMENT + " ORDER BY position, updatedAt")
    fun observeBookingReceipts(bookingId: UUID): Flow<List<AttachmentEntity>>

    /** HQ-06: the lab reports of an analysis. */
    @Query("SELECT * FROM attachment WHERE analysisId = :analysisId AND " + VISIBLE_ATTACHMENT + " ORDER BY position, updatedAt")
    fun observeReports(analysisId: UUID): Flow<List<AttachmentEntity>>

    @Query("SELECT analysisId, COUNT(*) AS reports FROM attachment WHERE analysisId IS NOT NULL AND " + VISIBLE_ATTACHMENT + " GROUP BY analysisId")
    fun observeReportCounts(): Flow<Map<@MapColumn("analysisId") UUID, @MapColumn("reports") Int>>

    /** KO-05: the papers of the Körstelle of a Körung result. */
    @Query("SELECT * FROM attachment WHERE koerungId = :koerungId AND " + VISIBLE_ATTACHMENT + " ORDER BY position, updatedAt")
    fun observePapers(koerungId: UUID): Flow<List<AttachmentEntity>>

    @Query("SELECT koerungId, COUNT(*) AS papers FROM attachment WHERE koerungId IS NOT NULL AND " + VISIBLE_ATTACHMENT + " GROUP BY koerungId")
    fun observePaperCounts(): Flow<Map<@MapColumn("koerungId") UUID, @MapColumn("papers") Int>>

    /** PH-05: how many photos each inspection has. */
    @Query("SELECT inspectionId, COUNT(*) AS photos FROM attachment WHERE inspectionId IS NOT NULL AND " + VISIBLE_ATTACHMENT + " GROUP BY inspectionId")
    fun observePhotoCounts(): Flow<Map<@MapColumn("inspectionId") UUID, @MapColumn("photos") Int>>

    @Query("SELECT purchaseId, COUNT(*) AS receipts FROM attachment WHERE purchaseId IS NOT NULL AND " + VISIBLE_ATTACHMENT + " GROUP BY purchaseId")
    fun observeReceiptCounts(): Flow<Map<@MapColumn("purchaseId") UUID, @MapColumn("receipts") Int>>

    /** AT-10: every live attachment, for the files and the status. */
    @Query("SELECT * FROM attachment WHERE " + VISIBLE_ATTACHMENT)
    fun observeAllLive(): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachment WHERE id = :id AND " + VISIBLE_ATTACHMENT)
    suspend fun findLive(id: UUID): AttachmentEntity?

    @Query("SELECT COUNT(*) FROM attachment WHERE inspectionId = :inspectionId AND deletedAt IS NULL")
    suspend fun countOfInspection(inspectionId: UUID): Int

    @Query("SELECT COUNT(*) FROM attachment WHERE purchaseId = :purchaseId AND deletedAt IS NULL")
    suspend fun countOfPurchase(purchaseId: UUID): Int

    @Query("SELECT COUNT(*) FROM attachment WHERE analysisId = :analysisId AND deletedAt IS NULL")
    suspend fun countOfAnalysis(analysisId: UUID): Int

    @Query("SELECT COUNT(*) FROM attachment WHERE bookingId = :bookingId AND deletedAt IS NULL")
    suspend fun countOfBooking(bookingId: UUID): Int

    @Query("SELECT COUNT(*) FROM attachment WHERE koerungId = :koerungId AND deletedAt IS NULL")
    suspend fun countOfKoerung(koerungId: UUID): Int

    /** The next position of the owner: one more than the highest, so a removed photo leaves no clash. */
    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM attachment WHERE (inspectionId = :ownerId OR purchaseId = :ownerId OR analysisId = :ownerId OR bookingId = :ownerId OR koerungId = :ownerId) AND deletedAt IS NULL")
    suspend fun nextPosition(ownerId: UUID): Int

    /** AT-08: the keys of all records, live or deleted, to find files nobody refers to. */
    @Query("SELECT * FROM attachment")
    suspend fun allIncludingDeleted(): List<AttachmentEntity>

    @Insert
    suspend fun insert(attachment: AttachmentEntity)

    @Update
    suspend fun update(attachment: AttachmentEntity)

    /** Cascade from a deleted inspection (AT-09): every live row gets the parent's [at]. */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE inspectionId = :inspectionId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfInspection(inspectionId: UUID, at: Instant, by: UUID)

    /** Cascade from a deleted colony (AT-09): the photos of all its inspections. */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE inspectionId IN (SELECT id FROM inspection WHERE colonyId = :colonyId) AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)

    /** Cascade from a deleted purchase (TR-07). */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE purchaseId = :purchaseId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfPurchase(purchaseId: UUID, at: Instant, by: UUID)

    /** Cascade from a deleted booking (MO-05). */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE bookingId = :bookingId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBooking(bookingId: UUID, at: Instant, by: UUID)

    /** Cascade from a deleted Körung result (KO-05, AT-09). */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE koerungId = :koerungId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfKoerung(koerungId: UUID, at: Instant, by: UUID)

    /** Cascade from a deleted queen: the papers of all her results (KO-05, AT-09). */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE koerungId IN (SELECT id FROM koerung_result WHERE queenId = :queenId) AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfQueenResults(queenId: UUID, at: Instant, by: UUID)

    /** Cascade from a deleted analysis or a deleted batch (HQ-06, HQ-12). */
    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE analysisId = :analysisId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfAnalysis(analysisId: UUID, at: Instant, by: UUID)

    @Query(
        "UPDATE attachment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE analysisId IN (SELECT id FROM harvest_analysis WHERE batchId = :batchId) AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBatchAnalyses(batchId: UUID, at: Instant, by: UUID)
}
