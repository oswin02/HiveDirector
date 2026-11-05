package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/**
 * In-memory hives with the repository rules HM-12 and HM-16. Not loaded until [hives] is set. A hive's apiary is
 * the one given in [hives]; [migrate] changes it and records the stays like the real repository (WA-11, WA-12).
 */
class FakeHiveRepository : HiveRepository {
    val hives = MutableStateFlow<List<Hive>?>(null)

    /** Hives with an open placement, for HM-16. */
    val occupied = mutableSetOf<UUID>()
    val deleted = mutableListOf<UUID>()
    val stays = MutableStateFlow<List<HiveStay>>(emptyList())
    var today: LocalDate = TODAY

    override fun observeAll(): Flow<List<Hive>> =
        hives.filterNotNull().map { list -> list.sortedBy { it.number.value.lowercase() } }

    override fun observe(id: UUID): Flow<Hive?> = hives.filterNotNull().map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: HiveInput, id: UUID?): WriteResult<Hive> {
        if (id != null && (id in deleted || hives.value.orEmpty().any { it.meta.id == id })) {
            return WriteResult.Rejected(setOf(ValidationError.HIVE_EXISTS))
        }
        return save(input, testMeta(id ?: UUID.randomUUID()))
    }

    override suspend fun isDeleted(id: UUID): Boolean = id in deleted

    override suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive> {
        val existing = hives.value.orEmpty().find { it.meta.id == id } ?: return WriteResult.NotFound
        if (input.status == HiveStatus.RETIRED && id in occupied) return WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
        // WA-13: an edit leaves the apiary as it is.
        return save(input.copy(apiaryId = existing.apiaryId), existing.meta)
    }

    override fun observeStays(hiveId: UUID): Flow<List<HiveStay>> =
        stays.map { list -> list.filter { it.hiveId == hiveId }.sortedByDescending { it.from } }

    override fun observeAllStays(): Flow<List<HiveStay>> = stays

    override suspend fun migrate(hiveIds: List<UUID>, apiaryId: UUID, date: LocalDate): WriteResult<Unit> {
        val current = stays.value.toMutableList()
        // A hive given with an apiary but no stay yet stands there from long ago.
        hives.value.orEmpty().filter { hive -> hive.apiaryId != null && current.none { it.hiveId == hive.meta.id } }
            .forEach { current += HiveStay(testMeta(), it.meta.id, it.apiaryId!!, LocalDate.MIN) }
        return when (val plan = HiveStays.migrate(hiveIds, apiaryId, date, today, current)) {
            is HiveStays.Migration.Rejected -> WriteResult.Rejected(setOf(plan.error))
            is HiveStays.Migration.Planned -> {
                val closed = plan.closed.associateBy { it.meta.id }
                stays.value = current.map { closed[it.meta.id] ?: it } + plan.started.map { HiveStay(testMeta(), it, apiaryId, date) }
                hives.value = hives.value.orEmpty().map { if (it.meta.id in plan.started) it.copy(apiaryId = apiaryId) else it }
                WriteResult.Saved(Unit)
            }
        }
    }

    override suspend fun setType(hiveIds: List<UUID>, type: HiveType?, ownTypeId: UUID?): WriteResult<Int> {
        if (type != null && ownTypeId != null) return WriteResult.Rejected(setOf(ValidationError.HIVE_TWO_TYPES))
        val list = hives.value.orEmpty()
        if (hiveIds.any { id -> list.none { it.meta.id == id } }) return WriteResult.NotFound
        val changing = list.filter { it.meta.id in hiveIds && (it.type != type || it.ownTypeId != ownTypeId) }.map { it.meta.id }.toSet()
        hives.value = list.map { if (it.meta.id in changing) it.copy(type = type, ownTypeId = ownTypeId) else it }
        return WriteResult.Saved(changing.size)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (hives.value.orEmpty().none { it.meta.id == id }) return WriteResult.NotFound
        if (id in occupied) return WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
        deleted += id
        hives.value = hives.value.orEmpty().filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HiveInput, meta: RecordMeta): WriteResult<Hive> {
        val taken = hives.value.orEmpty().any {
            it.meta.id != meta.id && it.number.value.equals(input.number.trim(), ignoreCase = true)
        }
        if (taken) return WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_TAKEN))
        return when (val result = input.toEntity(meta)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                hives.value = hives.value.orEmpty().filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}
