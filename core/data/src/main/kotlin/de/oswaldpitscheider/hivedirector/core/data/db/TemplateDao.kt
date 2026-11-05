package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface TemplateDao {
    @Query("SELECT * FROM template WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM template WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<TemplateEntity>

    @Query("SELECT * FROM template WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): TemplateEntity?

    @Insert
    suspend fun insert(template: TemplateEntity)

    @Update
    suspend fun update(template: TemplateEntity)
}
