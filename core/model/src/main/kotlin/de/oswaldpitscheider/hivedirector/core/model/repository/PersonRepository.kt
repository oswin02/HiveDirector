package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** People of the operation (WA-01). A person is never deleted, only marked inactive. */
interface PersonRepository {
    /** Everyone, inactive people included, in natural order of their names. */
    fun observeAll(): Flow<List<Person>>

    /** The people offered for new records. */
    fun observeActive(): Flow<List<Person>>

    fun observe(id: UUID): Flow<Person?>

    suspend fun create(input: PersonInput): WriteResult<Person>

    suspend fun update(id: UUID, input: PersonInput): WriteResult<Person>
}
