package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The Körung results of the queens (KO-01, KO-02). Reads return live records only. "Today" is the device's local date. */
interface KoerungRepository {
    /** All live results, newest first. */
    fun observeAll(): Flow<List<KoerungResult>>

    fun observe(id: UUID): Flow<KoerungResult?>

    /** `Rejected(QUEEN_NOT_FOUND)` when the queen is not there. */
    suspend fun create(input: KoerungResultInput): WriteResult<KoerungResult>

    /** The queen of a result cannot change: [KoerungResultInput.queenId] is ignored. */
    suspend fun update(id: UUID, input: KoerungResultInput): WriteResult<KoerungResult>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
