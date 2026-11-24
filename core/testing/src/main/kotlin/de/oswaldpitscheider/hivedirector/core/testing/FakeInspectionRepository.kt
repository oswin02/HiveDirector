package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * In-memory inspections with the validation of [InspectionInput]. Today is [TODAY]. The hive is not
 * determined (IN-06 is tested against the Room repository), so [Inspection.hiveId] stays empty.
 */
class FakeInspectionRepository : InspectionRepository {
    val inspections = MutableStateFlow<List<Inspection>>(emptyList())

    override fun observeOfColony(colonyId: UUID): Flow<List<Inspection>> =
        inspections.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.date } }

    /** How often [observeAll] was called; screens that need only the latest inspections must not (LO-01). */
    var allReads = 0
        private set

    override fun observeAll(): Flow<List<Inspection>> {
        allReads++
        return inspections
    }

    override fun observeLatestPerColony(): Flow<List<Inspection>> =
        inspections.map { list -> list.groupBy { it.colonyId }.values.map { group -> group.maxBy { it.date } } }

    override fun observe(id: UUID): Flow<Inspection?> = inspections.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: InspectionInput): WriteResult<Inspection> =
        when (val result = input.toEntity(testMeta(), TODAY, hiveId = null)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                inspections.value = inspections.value + result.value
                WriteResult.Saved(result.value)
            }
        }

    /** IN-11: the version increases with every change. */
    override suspend fun update(id: UUID, input: InspectionInput): WriteResult<Inspection> {
        val existing = inspections.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), TODAY, existing.hiveId)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                inspections.value = inspections.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (inspections.value.none { it.meta.id == id }) return WriteResult.NotFound
        inspections.value = inspections.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
