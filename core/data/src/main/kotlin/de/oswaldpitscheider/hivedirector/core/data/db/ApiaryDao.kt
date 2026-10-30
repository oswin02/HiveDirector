package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface ApiaryDao {
    @Query("SELECT * FROM apiary WHERE deletedAt IS NULL ORDER BY name COLLATE NOCASE")
    fun observeLive(): Flow<List<ApiaryEntity>>

    @Query("SELECT * FROM apiary WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<ApiaryEntity?>

    @Query("SELECT * FROM apiary WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): ApiaryEntity?

    @Insert
    suspend fun insert(apiary: ApiaryEntity)

    @Update
    suspend fun update(apiary: ApiaryEntity)
}
