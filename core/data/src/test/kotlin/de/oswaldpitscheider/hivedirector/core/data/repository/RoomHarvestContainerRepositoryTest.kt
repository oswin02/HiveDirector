package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHarvestContainerRepositoryTest : DatabaseTest() {

    private val containers by lazy { RoomHarvestContainerRepository(db, clock, ids, devices) }

    private suspend fun create(name: String): HarvestContainer = (containers.create(HarvestContainerInput(name)) as WriteResult.Saved).value

    private val taken = WriteResult.Rejected(setOf(ValidationError.CONTAINER_NAME_TAKEN))

    @Test
    fun `HV-26 containers are added, listed in natural order and renamed`() = runTest {
        val bucket = create("Eimer 10")
        create("Eimer 2")
        create("Fass")

        assertEquals(listOf("Eimer 2", "Eimer 10", "Fass"), containers.observeAll().first().map { it.name })

        val renamed = (containers.update(bucket.meta.id, HarvestContainerInput("Eimer 11")) as WriteResult.Saved).value
        assertEquals(2, renamed.meta.version)
    }

    @Test
    fun `HV-26 a name another live container has is rejected, ignoring case, its own name is not`() = runTest {
        val bucket = create("Eimer 1")
        val barrel = create("Fass")

        assertEquals(taken, containers.create(HarvestContainerInput(" eimer 1 ")))
        assertEquals(taken, containers.update(barrel.meta.id, HarvestContainerInput("EIMER 1")))
        assertEquals("eimer 1", (containers.update(bucket.meta.id, HarvestContainerInput("eimer 1")) as WriteResult.Saved).value.name)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), containers.create(HarvestContainerInput(" ")))
    }

    @Test
    fun `HV-26 a deleted container is gone, its name can be used again`() = runTest {
        val bucket = create("Eimer 1")

        assertEquals(WriteResult.Saved(Unit), containers.delete(bucket.meta.id))

        assertEquals(emptyList<HarvestContainer>(), containers.observeAll().first())
        assertEquals(WriteResult.NotFound, containers.delete(bucket.meta.id))
        assertEquals(WriteResult.NotFound, containers.update(bucket.meta.id, HarvestContainerInput("X")))
        create("Eimer 1")
    }

    @Test
    fun `QR-47 a container is created with the UUID of its label`() = runTest {
        val id = UUID.randomUUID()

        val saved = (containers.create(HarvestContainerInput("Eimer 3"), id) as WriteResult.Saved).value

        assertEquals(id, saved.meta.id)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.CONTAINER_NAME_TAKEN)), containers.create(HarvestContainerInput("Eimer 4"), id))
        containers.delete(id)
        assertEquals(true, containers.isDeleted(id))
    }
}
