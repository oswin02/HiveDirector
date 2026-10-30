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
    suspend fun create(input: HiveInput): WriteResult<Hive>

    /** Rejects a taken number (HM-12) and retiring a hive with an open placement (HM-16). */
    suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive>

    /** Rejects a hive with an open placement (HM-16). Placements and inspections are kept (HM-18). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
