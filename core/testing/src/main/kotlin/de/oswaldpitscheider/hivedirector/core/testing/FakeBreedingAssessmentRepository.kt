package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingAssessments
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BreedingAssessmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory assessments with the rules of the input and of one assessment per colony and year; "today" is [TODAY]. Colonies are not checked. */
class FakeBreedingAssessmentRepository : BreedingAssessmentRepository {
    val assessments = MutableStateFlow<List<BreedingAssessment>>(emptyList())

    override fun observeAll(): Flow<List<BreedingAssessment>> = assessments.map { list -> list.sortedByDescending { it.year } }

    override fun observe(id: UUID): Flow<BreedingAssessment?> = assessments.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: BreedingAssessmentInput): WriteResult<BreedingAssessment> {
        val id = BreedingAssessments.id(input.colonyId, input.year)
        if (assessments.value.any { it.colonyId == input.colonyId && it.year == input.year }) return WriteResult.Rejected(setOf(ValidationError.ASSESSMENT_YEAR_TAKEN))
        return when (val result = input.toEntity(testMeta().copy(id = id), TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                assessments.value = assessments.value + result.value
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun update(id: UUID, input: BreedingAssessmentInput): WriteResult<BreedingAssessment> {
        val existing = assessments.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(colonyId = existing.colonyId, year = existing.year).toEntity(existing.meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                assessments.value = assessments.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (assessments.value.none { it.meta.id == id }) return WriteResult.NotFound
        assessments.value = assessments.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
