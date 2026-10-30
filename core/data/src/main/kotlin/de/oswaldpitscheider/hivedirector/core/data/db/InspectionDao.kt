package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Query
import java.time.Instant
import java.util.UUID

@Dao
interface InspectionDao {
    /** Cascade from a deleted colony (HM-25): every live row gets the colony's [at]. */
    @Query(
        "UPDATE inspection SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
