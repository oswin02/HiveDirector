package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomPersonRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : PersonRepository {
    private val persons = db.personDao()

    override fun observeAll(): Flow<List<Person>> =
        persons.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observeActive(): Flow<List<Person>> = observeAll().map { list -> list.filter { it.active } }

    override fun observe(id: UUID): Flow<Person?> = persons.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: PersonInput): WriteResult<Person> {
        val stamp = stamp(clock, devices)
        return input.toEntity(stamp.newMeta(ids)).saveWith { persons.insert(it.toEntity(syncedVersion = null)) }
    }

    override suspend fun update(id: UUID, input: PersonInput): WriteResult<Person> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = persons.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain())).saveWith { persons.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }
}
