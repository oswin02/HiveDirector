package de.oswaldpitscheider.hivedirector.feature.hives.hive

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory colonies and placements for reading. Writes are not needed by the hive screens. */
class FakeColonyRepository : ColonyRepository {
    val colonies = MutableStateFlow<List<Colony>>(emptyList())
    val placements = MutableStateFlow<List<ColonyPlacement>>(emptyList())

    override fun observeAll(): Flow<List<Colony>> = colonies.map { list -> list.sortedBy { it.name } }

    override fun observe(id: UUID): Flow<Colony?> = colonies.map { list -> list.find { it.meta.id == id } }

    override fun observePlacements(colonyId: UUID): Flow<List<ColonyPlacement>> =
        placements.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.from } }

    override fun observePlacementsOfHive(hiveId: UUID): Flow<List<ColonyPlacement>> =
        placements.map { list -> list.filter { it.hiveId == hiveId }.sortedByDescending { it.from } }

    override fun observeOpenPlacements(): Flow<List<ColonyPlacement>> = placements.map { list -> list.filter { it.to == null } }

    override suspend fun create(input: ColonyInput, placing: Placing?): WriteResult<Colony> = error("not needed")

    override suspend fun update(id: UUID, input: ColonyInput): WriteResult<Colony> = error("not needed")

    override suspend fun delete(id: UUID): WriteResult<Unit> = error("not needed")

    override suspend fun place(colonyId: UUID, placing: Placing): WriteResult<ColonyPlacement> = error("not needed")

    override suspend fun move(colonyId: UUID, toHiveId: UUID, on: LocalDate): WriteResult<ColonyPlacement> = error("not needed")
}
