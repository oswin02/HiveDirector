package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** AC-01, AC-02: the contacts of the apiaries. */
@Dao
interface ContactDao {
    @Query(
        "SELECT contact.*, (SELECT COUNT(*) FROM apiary WHERE apiary.contactId = contact.id AND apiary.deletedAt IS NULL) AS apiaryCount " +
            "FROM contact WHERE contact.deletedAt IS NULL",
    )
    fun observeAllWithApiaryCount(): Flow<List<ContactWithApiaryCount>>

    @Query("SELECT * FROM contact WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveById(id: UUID): Flow<ContactEntity?>

    @Query("SELECT * FROM contact WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): ContactEntity?

    @Insert
    suspend fun insert(contact: ContactEntity)

    @Update
    suspend fun update(contact: ContactEntity)
}
