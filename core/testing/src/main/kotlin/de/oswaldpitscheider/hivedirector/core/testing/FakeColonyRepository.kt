package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyNames
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory colonies and placements with the repository rules the screens rely on. Today is [TODAY]. */
class FakeColonyRepository : ColonyRepository {
    val colonies = MutableStateFlow<List<Colony>>(emptyList())
    val placements = MutableStateFlow<List<ColonyPlacement>>(emptyList())
    val deleted = mutableListOf<UUID>()

    /** Numbers of the hives the colonies live in, by hive id, for display names (LO-08). */
    val hiveNumbers = MutableStateFlow<Map<UUID, String>>(emptyMap())

    override fun observeAll(): Flow<List<Colony>> = colonies.map { list -> list.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.name }) }

    override fun observe(id: UUID): Flow<Colony?> = colonies.map { list -> list.find { it.meta.id == id } }

    override fun observeDisplayNames(): Flow<Map<UUID, String>> =
        combine(colonies, placements, hiveNumbers) { list, all, numbers -> ColonyNames.displayNames(list, all.filter { it.to == null }, numbers) }

    override fun observePlacements(colonyId: UUID): Flow<List<ColonyPlacement>> =
        placements.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.from } }

    override fun observePlacementsOfHive(hiveId: UUID): Flow<List<ColonyPlacement>> =
        placements.map { list -> list.filter { it.hiveId == hiveId }.sortedByDescending { it.from } }

    override fun observeAllPlacements(): Flow<List<ColonyPlacement>> = placements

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
                // BT-12: the form does not carry the exclusion; it stays.
                val updated = result.value.copy(breedingExclusion = existing.breedingExclusion)
                colonies.value = colonies.value.map { if (it.meta.id == id) updated else it }
                if (result.value.status != ColonyStatus.ACTIVE) {
                    placements.value = placements.value.map { if (it.colonyId == id && it.to == null) it.copy(to = TODAY) else it }
                }
                WriteResult.Saved(updated)
            }
        }
    }

    override suspend fun setBreedingExclusion(id: UUID, exclusion: BreedingExclusion?): WriteResult<Colony> {
        val existing = colonies.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val updated = existing.copy(breedingExclusion = exclusion)
        colonies.value = colonies.value.map { if (it.meta.id == id) updated else it }
        return WriteResult.Saved(updated)
    }

    override suspend fun skipInspections(ids: List<UUID>, on: LocalDate) {
        colonies.value = colonies.value.map { if (it.meta.id in ids) it.copy(inspectionSkippedOn = on) else it }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> = deleteAll(listOf(id))

    override suspend fun deleteAll(ids: List<UUID>): WriteResult<Unit> {
        if (ids.any { id -> colonies.value.none { it.meta.id == id } }) return WriteResult.NotFound
        deleted += ids
        colonies.value = colonies.value.filterNot { it.meta.id in ids }
        placements.value = placements.value.filterNot { it.colonyId in ids }
        return WriteResult.Saved(Unit)
    }

    /** Hives that are retired, for HM-31. The hive fake is not consulted. */
    val retiredHives = mutableSetOf<UUID>()

    override suspend fun place(colonyId: UUID, placing: Placing): WriteResult<ColonyPlacement> {
        if (open(colonyId) != null) return WriteResult.Rejected(setOf(ValidationError.COLONY_ALREADY_PLACED))
        return openPlacement(colonyId, placing.hiveId, placing.from ?: TODAY, closing = null)
    }

    /** HM-30: closes the open placement and opens the new one on the same date. */
    override suspend fun move(colonyId: UUID, toHiveId: UUID, on: LocalDate): WriteResult<ColonyPlacement> {
        val current = open(colonyId) ?: return WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_PLACED))
        return openPlacement(colonyId, toHiveId, on, closing = current)
    }

    private fun open(colonyId: UUID) = placements.value.find { it.colonyId == colonyId && it.to == null }

    /** The rules HM-31, HM-36, HM-37 and HM-38 as the repository applies them. */
    private fun openPlacement(colonyId: UUID, hiveId: UUID, from: LocalDate, closing: ColonyPlacement?): WriteResult<ColonyPlacement> {
        val colony = colonies.value.find { it.meta.id == colonyId } ?: return WriteResult.NotFound
        val errors = buildSet {
            if (colony.status != ColonyStatus.ACTIVE) add(ValidationError.COLONY_NOT_ACTIVE)
            if (from > TODAY) add(ValidationError.DATE_IN_FUTURE)
            if (closing != null && from < closing.from) add(ValidationError.END_BEFORE_START)
            if (hiveId in retiredHives) add(ValidationError.HIVE_RETIRED)
            if (placements.value.any { it.hiveId == hiveId && it.to == null }) add(ValidationError.HIVE_OCCUPIED)
            val earlier = placements.value.filter { it.hiveId == hiveId || it.colonyId == colonyId }
            if (earlier.any { it.to != null && it.to!! > from }) add(ValidationError.PLACEMENT_OVERLAPS)
        }
        if (errors.isNotEmpty()) return WriteResult.Rejected(errors)
        val placement = ColonyPlacement(testMeta(), colonyId, hiveId, from)
        placements.value = placements.value.map { if (it == closing) it.copy(to = from) else it } + placement
        return WriteResult.Saved(placement)
    }
}
