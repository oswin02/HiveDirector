package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface ColonyDao {
    @Query("SELECT * FROM colony WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    fun observeLive(): Flow<List<ColonyEntity>>

    @Query("SELECT * FROM colony WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<ColonyEntity?>

    @Query("SELECT * FROM colony WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): ColonyEntity?

    @Insert
    suspend fun insert(colony: ColonyEntity)

    @Update
    suspend fun update(colony: ColonyEntity)
}
