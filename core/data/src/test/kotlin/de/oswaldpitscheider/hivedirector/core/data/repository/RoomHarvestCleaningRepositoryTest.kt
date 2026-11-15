package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestCleaningInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHarvestCleaningRepositoryTest : DatabaseTest() {

    private val cleanings by lazy { RoomHarvestCleaningRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val day = LocalDate.of(2026, 6, 10)

    private fun input(date: LocalDate = day, agent: String? = "Spülmittel", person: UUID? = null) =
        HarvestCleaningInput(date, setOf(CleaningItem.EQUIPMENT, CleaningItem.ROOM), setOf(CleaningCheck.RUST), agent, person, "ok")

    @Test
    fun `HQ-13 a cleaning is saved with its sets, listed newest first and found`() = runTest {
        val first = (cleanings.create(input(day)) as WriteResult.Saved).value
        later()
        val second = (cleanings.create(input(day.plusDays(2), person = device)) as WriteResult.Saved).value

        assertEquals(listOf(1, setOf(CleaningItem.EQUIPMENT, CleaningItem.ROOM), setOf(CleaningCheck.RUST), "Spülmittel"), listOf(first.meta.version, first.cleaned, first.checked, first.agent))
        assertEquals(listOf(second.meta.id, first.meta.id), cleanings.observeAll().first().map { it.meta.id })
        assertEquals(second, cleanings.find(second.meta.id))
        assertEquals(device, second.personId)
        assertNull(cleanings.find(UUID.randomUUID()))
    }

    @Test
    fun `HQ-13 a cleaning is edited and deleted`() = runTest {
        val saved = (cleanings.create(input()) as WriteResult.Saved).value
        later()

        val changed = (cleanings.update(saved.meta.id, input(agent = "Bodenreiniger")) as WriteResult.Saved).value
        assertEquals(listOf(2, "Bodenreiniger"), listOf(changed.meta.version, changed.agent))

        assertTrue(cleanings.delete(saved.meta.id) is WriteResult.Saved)
        assertTrue(cleanings.observeAll().first().isEmpty())
        assertEquals(WriteResult.NotFound, cleanings.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, cleanings.update(saved.meta.id, input()))
    }

    @Test
    fun `HQ-13 an empty cleaning or one without an agent is rejected`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.CLEANING_EMPTY)), cleanings.create(HarvestCleaningInput(day)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.AGENT_INVALID)), cleanings.create(input(agent = null)))
    }
}
