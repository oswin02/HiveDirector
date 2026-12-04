package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyFormations
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyMergeRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.FormedColony
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * In-memory formations with the rules of the input; "today" is [TODAY]. It makes the new colony as a record in [formed], but no
 * hive, queen or task: those belong to the real repository, which the tests of the data layer cover.
 */
class FakeColonyFormationRepository : ColonyFormationRepository {
    val formations = MutableStateFlow<List<ColonyFormation>>(emptyList())

    /** The requests that were made, in order. */
    val requests = mutableListOf<ColonyFormationRequest>()

    /** The merges that were made, in order. */
    val mergeRequests = mutableListOf<ColonyMergeRequest>()

    /** The colonies the fake made, in order. */
    val formed = mutableListOf<Colony>()

    override fun observeAll(): Flow<List<ColonyFormation>> = formations.map { list -> list.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<ColonyFormation?> = formations.map { list -> list.find { it.meta.id == id } }

    override fun observeOfColony(colonyId: UUID): Flow<List<ColonyFormation>> =
        formations.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.date } }

    override suspend fun form(request: ColonyFormationRequest): WriteResult<FormedColony> {
        if (request.formation.kind == FormationKind.MERGE) return WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_IS_MERGE))
        val colony = Colony(testMeta(), name = request.colonyName, origin = ColonyFormations.originOf(request.formation.kind))
        return when (val result = request.formation.toEntity(testMeta(), colony.meta.id, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                requests += request
                formed += colony
                formations.value = formations.value + result.value
                WriteResult.Saved(FormedColony(colony, result.value))
            }
        }
    }

    override suspend fun merge(request: ColonyMergeRequest): WriteResult<ColonyFormation> {
        val input = request.formation
        if (input.kind != FormationKind.MERGE) return WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_NOT_MERGE))
        if (input.motherColonyId == request.stayingColonyId) return WriteResult.Rejected(setOf(ValidationError.FORMATION_MERGE_SAME_COLONY))
        return when (val result = input.toEntity(testMeta(), request.stayingColonyId, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                mergeRequests += request
                formations.value = formations.value + result.value
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun update(id: UUID, input: ColonyFormationInput): WriteResult<ColonyFormation> {
        val saved = formations.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val kept = input.copy(kind = saved.kind, motherColonyId = saved.motherColonyId, queenGiven = saved.queenGiven, queenId = saved.queenId, rearingSeriesId = saved.rearingSeriesId)
        return when (val result = kept.toEntity(saved.meta, saved.colonyId, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                formations.value = formations.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (formations.value.none { it.meta.id == id }) return WriteResult.NotFound
        formations.value = formations.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
