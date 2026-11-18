package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SugarTestInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Needle and powdered sugar tests of the colonies (BT-09 to BT-11). Reads return live records only. "Today" is the device's local date. */
interface VarroaTestRepository {
    /** All live needle tests, newest first. */
    fun observeNeedleTests(): Flow<List<NeedleTest>>

    /** All live powdered sugar tests, newest first. */
    fun observeSugarTests(): Flow<List<SugarTest>>

    fun observeNeedleTest(id: UUID): Flow<NeedleTest?>

    fun observeSugarTest(id: UUID): Flow<SugarTest?>

    /** BT-09: `Rejected(COLONY_NOT_FOUND)` when the colony is not there. */
    suspend fun create(input: NeedleTestInput): WriteResult<NeedleTest>

    /** BT-10: `Rejected(COLONY_NOT_FOUND)` when the colony is not there. */
    suspend fun create(input: SugarTestInput): WriteResult<SugarTest>

    /** The colony of a test cannot change: [NeedleTestInput.colonyId] is ignored. */
    suspend fun update(id: UUID, input: NeedleTestInput): WriteResult<NeedleTest>

    suspend fun update(id: UUID, input: SugarTestInput): WriteResult<SugarTest>

    suspend fun deleteNeedleTest(id: UUID): WriteResult<Unit>

    suspend fun deleteSugarTest(id: UUID): WriteResult<Unit>
}
