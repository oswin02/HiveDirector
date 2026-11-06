package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface HiveTypeSettingDao {
    @Query("SELECT * FROM hive_type_setting WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<HiveTypeSettingEntity>>

    /** Also a record deleted on another device: a new change brings it back. */
    @Query("SELECT * FROM hive_type_setting WHERE id = :id")
    suspend fun find(id: UUID): HiveTypeSettingEntity?

    @Insert
    suspend fun insert(setting: HiveTypeSettingEntity)

    @Update
    suspend fun update(setting: HiveTypeSettingEntity)
}
