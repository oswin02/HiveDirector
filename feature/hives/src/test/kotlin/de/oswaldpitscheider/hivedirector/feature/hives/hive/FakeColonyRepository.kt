package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.feature.hives.TODAY
import de.oswaldpitscheider.hivedirector.feature.hives.testMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory colonies and placements with the repository rules the screens rely on. Today is [TODAY]. */
class FakeColonyRepository : ColonyRepository {
    val colonies = MutableStateFlow<List<Colony>>(emptyList())
    val placements = MutableStateFlow<List<ColonyPlacement>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<Colony>> = colonies.map { list -> list.sortedBy { it.name } }

    override fun observe(id: UUID): Flow<Colony?> = colonies.map { list -> list.find { it.meta.id == id } }

    override fun observePlacements(colonyId: UUID): Flow<List<ColonyPlacement>> =
        placements.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.from } }

    override fun observePlacementsOfHive(hiveId: UUID): Flow<List<ColonyPlacement>> =
        placements.map { list -> list.filter { it.hiveId == hiveId }.sortedByDescending { it.from } }

    override fun observeOpenPlacements(): Flow<List<ColonyPlacement>> = placements.map { list -> list.filter { it.to == null } }

    /** HM-21: a placement only goes into a hive without an open placement. */
    override suspend fun create(input: ColonyInput, placing: Placing?): WriteResult<Colony> {
        if (placing != null && placements.value.any { it.hiveId == placing.hiveId && it.to == null }) {
            return WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
        }
        return when (val result = input.toEntity(testMeta(), TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                colonies.value = colonies.value + result.value
                if (placing != null) {
                    placements.value = placements.value +
                        ColonyPlacement(testMeta(), result.value.meta.id, placing.hiveId, placing.from ?: TODAY)
                }
                WriteResult.Saved(result.value)
            }
        }
    }

    /** HM-24: leaving ACTIVE closes the open placement with today's date. */
    override suspend fun update(id: UUID, input: ColonyInput): WriteResult<Colony> {
        val existing = colonies.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                colonies.value = colonies.value.map { if (it.meta.id == id) result.value else it }
                if (result.value.status != ColonyStatus.ACTIVE) {
                    placements.value = placements.value.map { if (it.colonyId == id && it.to == null) it.copy(to = TODAY) else it }
                }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (colonies.value.none { it.meta.id == id }) return WriteResult.NotFound
        deleted += id
        colonies.value = colonies.value.filterNot { it.meta.id == id }
        placements.value = placements.value.filterNot { it.colonyId == id }
        return WriteResult.Saved(Unit)
    }

    override suspend fun place(colonyId: UUID, placing: Placing): WriteResult<ColonyPlacement> = error("not needed")

    override suspend fun move(colonyId: UUID, toHiveId: UUID, on: LocalDate): WriteResult<ColonyPlacement> = error("not needed")
}
