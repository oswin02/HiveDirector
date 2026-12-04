package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** RS-23: the mating stations typed by the beekeeper (ADR 0113). */
@Dao
interface MatingStationDao {
    @Query("SELECT * FROM mating_station WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<MatingStationEntity>>

    @Query("SELECT * FROM mating_station WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<MatingStationEntity?>

    @Query("SELECT * FROM mating_station WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): MatingStationEntity?

    @Insert
    suspend fun insert(station: MatingStationEntity)

    @Update
    suspend fun update(station: MatingStationEntity)
}
