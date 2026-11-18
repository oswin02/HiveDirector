package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SugarTestInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomVarroaTestRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : VarroaTestRepository {
    private val tests = db.varroaTestDao()

    override fun observeNeedleTests(): Flow<List<NeedleTest>> = tests.observeLiveNeedleTests().map { rows -> rows.map { it.toDomain() } }

    override fun observeSugarTests(): Flow<List<SugarTest>> = tests.observeLiveSugarTests().map { rows -> rows.map { it.toDomain() } }

    override fun observeNeedleTest(id: UUID): Flow<NeedleTest?> = tests.observeLiveNeedleTest(id).map { it?.toDomain() }

    override fun observeSugarTest(id: UUID): Flow<SugarTest?> = tests.observeLiveSugarTest(id).map { it?.toDomain() }

    override suspend fun create(input: NeedleTestInput): WriteResult<NeedleTest> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            if (db.colonyDao().findLive(input.colonyId) == null) return@withTransaction WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))
            input.toEntity(stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { tests.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun create(input: SugarTestInput): WriteResult<SugarTest> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            if (db.colonyDao().findLive(input.colonyId) == null) return@withTransaction WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))
            input.toEntity(stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { tests.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: NeedleTestInput): WriteResult<NeedleTest> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tests.findLiveNeedleTest(id) ?: return@withTransaction WriteResult.NotFound
            input.copy(colonyId = row.colonyId).toEntity(stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { tests.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun update(id: UUID, input: SugarTestInput): WriteResult<SugarTest> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tests.findLiveSugarTest(id) ?: return@withTransaction WriteResult.NotFound
            input.copy(colonyId = row.colonyId).toEntity(stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { tests.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun deleteNeedleTest(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tests.findLiveNeedleTest(id) ?: return@withTransaction WriteResult.NotFound
            val test = row.toDomain()
            tests.update(test.copy(meta = stamp.delete(test.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun deleteSugarTest(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tests.findLiveSugarTest(id) ?: return@withTransaction WriteResult.NotFound
            val test = row.toDomain()
            tests.update(test.copy(meta = stamp.delete(test.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
