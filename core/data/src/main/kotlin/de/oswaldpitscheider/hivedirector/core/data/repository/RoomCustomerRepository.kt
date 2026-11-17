package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.CustomerEntity
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomCustomerRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : CustomerRepository {
    private val sales = db.salesDao()

    // Sorted in Kotlin, because SQLite ignores case for ASCII letters only.
    override fun observeAll(): Flow<List<Customer>> = sales.observeLiveCustomers().map { rows -> rows.map { it.toDomain() }.sortedBy { it.name.lowercase() } }

    override fun observe(id: UUID): Flow<Customer?> = sales.observeLiveCustomer(id).map { it?.toDomain() }

    override suspend fun create(input: CustomerInput): WriteResult<Customer> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), active = true).saveWith { sales.insertCustomer(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: CustomerInput): WriteResult<Customer> = change(id) { row, stamp ->
        input.toEntity(stamp.touch(row.meta.toDomain()), row.active)
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<Customer> = change(id) { row, stamp ->
        val customer = row.toDomain()
        CustomerInput(customer.name, customer.retailer, customer.phone, customer.address, customer.notes).toEntity(stamp.touch(customer.meta), active)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveCustomer(id) ?: return@withTransaction WriteResult.NotFound
            val customer = row.toDomain()
            sales.updateCustomer(customer.copy(meta = stamp.delete(customer.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun change(id: UUID, build: (CustomerEntity, RecordStamp) -> Validated<Customer>): WriteResult<Customer> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveCustomer(id) ?: return@withTransaction WriteResult.NotFound
            build(row, stamp).saveWith { sales.updateCustomer(it.toEntity(row.meta.syncedVersion)) }
        }
    }
}
