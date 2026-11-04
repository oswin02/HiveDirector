package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveSetUp
import de.oswaldpitscheider.hivedirector.core.model.repository.Occupant
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomHiveSetupTest : DatabaseTest() {

    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val setup by lazy { RoomHiveSetup(db, hives, colonies) }
    private val labelId = UUID.fromString("3f2a9c1e-7b4d-4c2a-9e1f-0a1b2c3d4e5f")
    private val today by lazy { now.atZone(ZoneOffset.UTC).toLocalDate() }

    private suspend fun colony(name: String, status: ColonyStatus = ColonyStatus.ACTIVE): Colony =
        (colonies.create(ColonyInput(name = name, status = status)) as WriteResult.Saved).value

    @Test
    fun `QR-27 a new colony is saved with the hive and placed in it from today`() = runTest {
        val result = setup.create(HiveInput("V-007"), labelId, Occupant.NewColony) as WriteResult.Saved<HiveSetUp>

        val colony = colonies.observeAll().first().single()
        assertEquals(labelId, result.value.hive.meta.id)
        assertEquals(colony.meta.id, result.value.colonyId)
        assertNull(colony.name)
        val placement = colonies.observePlacements(colony.meta.id).first().single()
        assertEquals(labelId, placement.hiveId)
        assertEquals(today, placement.from)
        assertNull(placement.to)
    }

    @Test
    fun `QR-27 an existing colony without a hive is placed in the new hive from today`() = runTest {
        val swarm = colony("Schwarm")

        val result = setup.create(HiveInput("V-007"), labelId, Occupant.Existing(swarm.meta.id)) as WriteResult.Saved<HiveSetUp>

        assertEquals(swarm.meta.id, result.value.colonyId)
        assertEquals(listOf(swarm), colonies.observeAll().first())
        assertEquals(labelId, colonies.observePlacements(swarm.meta.id).first().single().hiveId)
    }

    @Test
    fun `QR-27 with nothing only the hive is saved`() = runTest {
        val result = setup.create(HiveInput("V-007"), labelId, Occupant.None) as WriteResult.Saved<HiveSetUp>

        assertNull(result.value.colonyId)
        assertEquals(listOf("V-007"), hives.observeAll().first().map { it.number.value })
        assertTrue(colonies.observeAll().first().isEmpty())
    }

    @Test
    fun `QR-27 when the colony cannot be placed, the hive is not saved either`() = runTest {
        val gone = colony("Abgegangen", status = ColonyStatus.DEAD)

        val result = setup.create(HiveInput("V-007"), labelId, Occupant.Existing(gone.meta.id))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_ACTIVE)), result)
        assertNull(hives.observe(labelId).first())
        assertTrue(hives.observeAllStays().first().isEmpty())
    }

    @Test
    fun `QR-27 a rejected hive saves no colony`() = runTest {
        hives.create(HiveInput("V-007"))

        val result = setup.create(HiveInput("v-007"), labelId, Occupant.NewColony)

        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_TAKEN)), result)
        assertTrue(colonies.observeAll().first().isEmpty())
    }
}
