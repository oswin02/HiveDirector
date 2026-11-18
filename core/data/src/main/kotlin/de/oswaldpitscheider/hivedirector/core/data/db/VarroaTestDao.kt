package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** BT-09 to BT-11: needle and powdered sugar tests of the colonies. */
@Dao
interface VarroaTestDao {
    @Query("SELECT * FROM needle_test WHERE deletedAt IS NULL ORDER BY date DESC")
    fun observeLiveNeedleTests(): Flow<List<NeedleTestEntity>>

    @Query("SELECT * FROM needle_test WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveNeedleTest(id: UUID): Flow<NeedleTestEntity?>

    @Query("SELECT * FROM needle_test WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveNeedleTest(id: UUID): NeedleTestEntity?

    @Insert
    suspend fun insert(test: NeedleTestEntity)

    @Update
    suspend fun update(test: NeedleTestEntity)

    @Query("SELECT * FROM sugar_test WHERE deletedAt IS NULL ORDER BY date DESC")
    fun observeLiveSugarTests(): Flow<List<SugarTestEntity>>

    @Query("SELECT * FROM sugar_test WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveSugarTest(id: UUID): Flow<SugarTestEntity?>

    @Query("SELECT * FROM sugar_test WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveSugarTest(id: UUID): SugarTestEntity?

    @Insert
    suspend fun insert(test: SugarTestEntity)

    @Update
    suspend fun update(test: SugarTestEntity)

    /** HM-25: deletes the colony's live tests with the colony's [at]. */
    @Query(
        "UPDATE needle_test SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveNeedleTestsOfColony(colonyId: UUID, at: Instant, by: UUID)

    @Query(
        "UPDATE sugar_test SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveSugarTestsOfColony(colonyId: UUID, at: Instant, by: UUID)

    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID) {
        deleteLiveNeedleTestsOfColony(colonyId, at, by)
        deleteLiveSugarTestsOfColony(colonyId, at, by)
    }
}
