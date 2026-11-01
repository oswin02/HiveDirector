package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Hives on this device. Reads return live (not deleted) records only. */
interface HiveRepository {
    /** Live hives, sorted by number ignoring case. */
    fun observeAll(): Flow<List<Hive>>

    fun observe(id: UUID): Flow<Hive?>

    /** Rejects a number used by another live hive, ignoring case (HM-12). */
    /** [id] is the UUID of a label printed in advance (QR-25); a new one is made when it is null. */
    suspend fun create(input: HiveInput, id: UUID? = null): WriteResult<Hive>

    /** QR-24: true when a hive with this UUID existed and was deleted. */
    suspend fun isDeleted(id: UUID): Boolean

    /** Rejects a taken number (HM-12) and retiring a hive with an open placement (HM-16). */
    suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive>

    /** Rejects a hive with an open placement (HM-16). Placements and inspections are kept (HM-18). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
