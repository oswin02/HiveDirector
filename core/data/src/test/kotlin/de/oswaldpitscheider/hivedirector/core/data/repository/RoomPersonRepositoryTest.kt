package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPersonRepositoryTest : DatabaseTest() {

    private val persons by lazy { RoomPersonRepository(db, clock, ids, devices) }

    private suspend fun create(name: String): Person = (persons.create(PersonInput(name)) as WriteResult.Saved).value

    @Test
    fun `WA-01 people are added, listed in natural order and renamed`() = runTest {
        val hans = create("Hans")
        create("Anna 10")
        create("Anna 2")

        assertEquals(listOf("Anna 2", "Anna 10", "Hans"), persons.observeAll().first().map { it.name })

        val renamed = (persons.update(hans.meta.id, PersonInput("Hans M.")) as WriteResult.Saved).value
        assertEquals(2, renamed.meta.version)
        assertEquals(renamed, persons.observe(hans.meta.id).first())
    }

    @Test
    fun `WA-01 an inactive person is still listed, but not offered`() = runTest {
        val hans = create("Hans")
        create("Anna")

        persons.update(hans.meta.id, PersonInput("Hans", active = false))

        assertEquals(listOf("Anna", "Hans"), persons.observeAll().first().map { it.name })
        assertEquals(listOf("Anna"), persons.observeActive().first().map { it.name })
    }

    @Test
    fun `WA-01 an invalid name is rejected`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), persons.create(PersonInput(" ")))
    }
}
