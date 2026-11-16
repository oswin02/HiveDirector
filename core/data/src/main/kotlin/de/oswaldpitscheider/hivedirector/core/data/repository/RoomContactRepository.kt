package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactSummary
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomContactRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : ContactRepository {
    private val contacts = db.contactDao()

    // Sorted in Kotlin, because SQLite ignores case for ASCII letters only.
    override fun observeAll(): Flow<List<ContactSummary>> = contacts.observeAllWithApiaryCount().map { rows ->
        rows.map { ContactSummary(it.contact.toDomain(), it.apiaryCount) }.sortedBy { it.contact.name.lowercase() }
    }

    override fun observe(id: UUID): Flow<Contact?> = contacts.observeLiveById(id).map { it?.toDomain() }

    override suspend fun create(input: ContactInput): WriteResult<Contact> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids)).saveWith { contacts.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: ContactInput): WriteResult<Contact> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = contacts.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain())).saveWith { contacts.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = contacts.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val contact = row.toDomain()
            contacts.update(contact.copy(meta = stamp.delete(contact.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
