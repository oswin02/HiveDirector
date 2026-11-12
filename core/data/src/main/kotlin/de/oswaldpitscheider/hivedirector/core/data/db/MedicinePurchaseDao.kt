package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** TR-01: the medicine purchases. The repository and the screens come with the treatment register. */
@Dao
interface MedicinePurchaseDao {
    @Query("SELECT * FROM medicine_purchase WHERE deletedAt IS NULL ORDER BY purchasedOn DESC, updatedAt DESC")
    fun observeLive(): Flow<List<MedicinePurchaseEntity>>

    @Query("SELECT * FROM medicine_purchase WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveById(id: UUID): Flow<MedicinePurchaseEntity?>

    @Query("SELECT * FROM medicine_purchase WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): MedicinePurchaseEntity?

    @Insert
    suspend fun insert(purchase: MedicinePurchaseEntity)

    @Update
    suspend fun update(purchase: MedicinePurchaseEntity)
}
