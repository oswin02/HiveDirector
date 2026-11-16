package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** AC-02: a contact with the number of its live apiaries. */
data class ContactSummary(val contact: Contact, val apiaryCount: Int)

/** The contacts of the apiaries (AC-01 to AC-04, AC-10). Reads return live (not deleted) records only. */
interface ContactRepository {
    /** Live contacts by name, ignoring case, each with the number of its live apiaries (AC-02). */
    fun observeAll(): Flow<List<ContactSummary>>

    fun observe(id: UUID): Flow<Contact?>

    suspend fun create(input: ContactInput): WriteResult<Contact>

    suspend fun update(id: UUID, input: ContactInput): WriteResult<Contact>

    /** AC-10: the apiaries keep their `contactId` and show no contact; no apiary is deleted. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
