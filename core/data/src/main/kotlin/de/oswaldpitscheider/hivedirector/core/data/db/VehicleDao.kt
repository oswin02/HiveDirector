package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** VL-01: the vehicles of the operation. */
@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicle WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveById(id: UUID): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicle WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): VehicleEntity?

    @Insert
    suspend fun insert(vehicle: VehicleEntity)

    @Update
    suspend fun update(vehicle: VehicleEntity)
}
