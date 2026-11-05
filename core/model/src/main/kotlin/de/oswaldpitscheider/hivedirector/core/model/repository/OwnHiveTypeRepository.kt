package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.validation.OwnHiveTypeInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The own hive types of the operation (HT-04 to HT-06, ADR 0042). */
interface OwnHiveTypeRepository {
    /** Live own types in natural order of their names (HT-03, LO-07). */
    fun observeAll(): Flow<List<OwnHiveType>>

    /** HT-06: how many live hives have each own type; types no hive has are missing. */
    fun observeUsage(): Flow<Map<UUID, Int>>

    /** Rejects a name another live own type has, ignoring case (HT-04). */
    suspend fun create(input: OwnHiveTypeInput): WriteResult<OwnHiveType>

    suspend fun update(id: UUID, input: OwnHiveTypeInput): WriteResult<OwnHiveType>

    /** Rejects a type a live hive has (HT-06). */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
