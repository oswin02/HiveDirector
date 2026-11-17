package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.ProductEntity
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomProductRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : ProductRepository {
    private val sales = db.salesDao()

    // Sorted in Kotlin, because SQLite ignores case for ASCII letters only.
    override fun observeAll(): Flow<List<Product>> = sales.observeLiveProducts().map { rows -> rows.map { it.toDomain() }.sortedBy { it.name.lowercase() } }

    override fun observe(id: UUID): Flow<Product?> = sales.observeLiveProduct(id).map { it?.toDomain() }

    override suspend fun create(input: ProductInput): WriteResult<Product> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), active = true)
                .withRules { if (nameTaken(input.name, except = null)) add(ValidationError.PRODUCT_NAME_TAKEN) }
                .saveWith { sales.insertProduct(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: ProductInput): WriteResult<Product> = change(id) { row, stamp ->
        input.toEntity(stamp.touch(row.meta.toDomain()), row.active)
            .withRules { if (nameTaken(input.name, except = id)) add(ValidationError.PRODUCT_NAME_TAKEN) }
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<Product> = change(id) { row, stamp ->
        val product = row.toDomain()
        ProductInput(product.name, product.honeyType, product.jarGrams, product.consumerPriceCents, product.retailerPriceCents)
            .toEntity(stamp.touch(product.meta), active)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveProduct(id) ?: return@withTransaction WriteResult.NotFound
            val product = row.toDomain()
            sales.updateProduct(product.copy(meta = stamp.delete(product.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun change(id: UUID, build: suspend (ProductEntity, RecordStamp) -> Validated<Product>): WriteResult<Product> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveProduct(id) ?: return@withTransaction WriteResult.NotFound
            build(row, stamp).saveWith { sales.updateProduct(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    /** SA-01: another live product has this name, ignoring case. */
    private suspend fun nameTaken(name: String, except: UUID?): Boolean {
        val wanted = name.trim().lowercase()
        return sales.liveProducts().any { it.meta.id != except && it.name.lowercase() == wanted }
    }
}
