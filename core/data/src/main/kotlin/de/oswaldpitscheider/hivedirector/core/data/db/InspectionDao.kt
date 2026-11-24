package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface InspectionDao {
    /** Newest first (IN-10). */
    @Query("SELECT * FROM inspection WHERE colonyId = :colonyId AND " + VISIBLE_CHILD_OF_COLONY + " ORDER BY date DESC, updatedAt DESC")
    fun observeLiveOfColony(colonyId: UUID): Flow<List<InspectionEntity>>

    @Query("SELECT * FROM inspection WHERE " + VISIBLE_CHILD_OF_COLONY)
    fun observeAllLive(): Flow<List<InspectionEntity>>

    /** The newest live inspection of each colony: latest date, then latest change (LO-01). */
    @Query(
        "SELECT * FROM inspection AS i WHERE " + VISIBLE_CHILD_OF_COLONY + " AND NOT EXISTS (" +
            "SELECT 1 FROM inspection AS n WHERE n.colonyId = i.colonyId AND n.deletedAt IS NULL AND " +
            "(n.date > i.date OR (n.date = i.date AND (n.updatedAt > i.updatedAt OR (n.updatedAt = i.updatedAt AND n.id > i.id)))))",
    )
    fun observeLatestLivePerColony(): Flow<List<InspectionEntity>>

    @Query("SELECT * FROM inspection WHERE id = :id AND " + VISIBLE_CHILD_OF_COLONY)
    fun observeLive(id: UUID): Flow<InspectionEntity?>

    @Query("SELECT * FROM inspection WHERE id = :id AND " + VISIBLE_CHILD_OF_COLONY)
    suspend fun findLive(id: UUID): InspectionEntity?

    @Insert
    suspend fun insert(inspection: InspectionEntity)

    @Update
    suspend fun update(inspection: InspectionEntity)

    /** Cascade from a deleted colony (HM-25): every live row gets the parent's [at]. */
    @Query(
        "UPDATE inspection SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
