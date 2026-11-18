package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.validation.BreedingAssessmentInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The yearly breeding assessments of the colonies (BT-06, BT-07). Reads return live records only. */
interface BreedingAssessmentRepository {
    /** All live assessments, newest year first. */
    fun observeAll(): Flow<List<BreedingAssessment>>

    fun observe(id: UUID): Flow<BreedingAssessment?>

    /**
     * BT-06: the id comes from colony and year. `Rejected(COLONY_NOT_FOUND)` without the colony, `Rejected(ASSESSMENT_YEAR_TAKEN)`
     * when the colony has a live assessment of the year; one deleted earlier is made live again.
     */
    suspend fun create(input: BreedingAssessmentInput): WriteResult<BreedingAssessment>

    /** The colony and the year of an assessment do not change: they are ignored in [input]. */
    suspend fun update(id: UUID, input: BreedingAssessmentInput): WriteResult<BreedingAssessment>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
