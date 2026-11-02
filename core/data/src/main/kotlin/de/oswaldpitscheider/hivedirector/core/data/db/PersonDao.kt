package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface PersonDao {
    @Query("SELECT * FROM person WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM person WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<PersonEntity?>

    @Query("SELECT * FROM person WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): PersonEntity?

    @Insert
    suspend fun insert(person: PersonEntity)

    @Update
    suspend fun update(person: PersonEntity)
}
