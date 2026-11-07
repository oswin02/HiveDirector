package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ContainerTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomContainerTypeRepositoryTest : DatabaseTest() {

    private val types by lazy { RoomContainerTypeRepository(db, clock, ids, devices) }
    private val containers by lazy { RoomHarvestContainerRepository(db, clock, ids, devices) }

    private suspend fun create(input: ContainerTypeInput): ContainerType = (types.create(input) as WriteResult.Saved).value

    @Test
    fun `HV-28 container types are added with prefix and size, listed in natural order and changed`() = runTest {
        val bucket = create(ContainerTypeInput(name = "Eimer 25 kg", labelWidthMm = "50", labelHeightMm = "50"))
        create(ContainerTypeInput(name = "Fass", prefix = "F-"))

        assertEquals(listOf("Eimer 25 kg" to "EI-", "Fass" to "F-"), types.observeAll().first().map { it.name to it.prefix })
        assertEquals(LabelSize(50, 50), types.observeAll().first().first().labelSize)

        val changed = (types.update(bucket.meta.id, ContainerTypeInput(name = "Eimer", prefix = "E-")) as WriteResult.Saved).value
        assertEquals(listOf(2, null), listOf(changed.meta.version, changed.labelSize))
    }

    @Test
    fun `HV-28 a name another live container type has is rejected, ignoring case`() = runTest {
        create(ContainerTypeInput(name = "Fass"))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.CONTAINER_TYPE_NAME_TAKEN)), types.create(ContainerTypeInput(name = " FASS ")))
    }

    @Test
    fun `HV-28 HV-29 a type a live container has cannot be deleted, the usage is counted, an unused one is deleted`() = runTest {
        val bucket = create(ContainerTypeInput(name = "Eimer"))
        val barrel = create(ContainerTypeInput(name = "Fass"))
        val container = (containers.create(HarvestContainerInput("Eimer 1", typeId = bucket.meta.id)) as WriteResult.Saved).value

        assertEquals(bucket.meta.id, containers.observeAll().first().single().typeId)
        assertEquals(mapOf(bucket.meta.id to 1), types.observeUsage().first())
        assertEquals(WriteResult.Rejected(setOf(ValidationError.CONTAINER_TYPE_IN_USE)), types.delete(bucket.meta.id))
        assertEquals(WriteResult.Saved(Unit), types.delete(barrel.meta.id))
        assertEquals(listOf("Eimer"), types.observeAll().first().map { it.name })
        assertEquals(container.meta.id, containers.observeAll().first().single().meta.id)
    }
}
