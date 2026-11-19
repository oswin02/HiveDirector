package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** KO-01: the Körung results of the queens. */
@Dao
interface KoerungResultDao {
    @Query("SELECT * FROM koerung_result WHERE deletedAt IS NULL ORDER BY date DESC")
    fun observeLive(): Flow<List<KoerungResultEntity>>

    @Query("SELECT * FROM koerung_result WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<KoerungResultEntity?>

    @Query("SELECT * FROM koerung_result WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): KoerungResultEntity?

    @Insert
    suspend fun insert(result: KoerungResultEntity)

    @Update
    suspend fun update(result: KoerungResultEntity)

    /** Deletes the queen's live results with the queen's [at]. */
    @Query(
        "UPDATE koerung_result SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE queenId = :queenId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfQueen(queenId: UUID, at: Instant, by: UUID)
}
