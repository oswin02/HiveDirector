package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.MedicinePurchaseInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomMedicinePurchaseRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : MedicinePurchaseRepository {
    private val purchases = db.medicinePurchaseDao()

    override fun observeAll(): Flow<List<MedicinePurchase>> = purchases.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<MedicinePurchase?> = purchases.observeLiveById(id).map { it?.toDomain() }

    override suspend fun create(input: MedicinePurchaseInput): WriteResult<MedicinePurchase> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { purchases.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: MedicinePurchaseInput): WriteResult<MedicinePurchase> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = purchases.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain()), stamp.today(zones.zone())).saveWith { purchases.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = purchases.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val purchase = row.toDomain()
            purchases.update(purchase.copy(meta = stamp.delete(purchase.meta)).toEntity(row.meta.syncedVersion))
            // TR-07: the receipts share the purchase's deletedAt, so they come back with it (SY-18).
            db.attachmentDao().deleteLiveOfPurchase(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }
}
