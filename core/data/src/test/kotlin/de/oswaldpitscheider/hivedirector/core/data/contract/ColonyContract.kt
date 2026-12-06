package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHiveRepository
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [ColonyRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class ColonyContract {
    protected abstract fun repository(): ColonyRepository

    /** A hive the colonies can be placed in, with the given [number]. */
    protected abstract suspend fun newHive(number: String): UUID

    private val colonies by lazy { repository() }

    private suspend fun create(input: ColonyInput = ColonyInput(name = "Linde"), placing: Placing? = null): Colony =
        (colonies.create(input, placing) as WriteResult.Saved).value

    private suspend fun open(): List<ColonyPlacement> = colonies.observeOpenPlacements().first()

    private suspend fun placementsOf(colony: Colony): List<ColonyPlacement> = colonies.observePlacements(colony.meta.id).first()

    @Test
    fun `HM-20 a colony without a name is saved and starts active`() = runTest {
        val colony = create(ColonyInput())

        assertNull(colony.name)
        assertEquals(ColonyStatus.ACTIVE, colony.status)
        assertEquals(colony, colonies.observe(colony.meta.id).first())
    }

    @Test
    fun `HM-22 an inspection interval out of range is rejected`() = runTest {
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE)),
            colonies.create(ColonyInput(name = "Linde", inspectionIntervalDays = 61)),
        )
        assertEquals(emptyList<Colony>(), colonies.observeAll().first())
    }

    @Test
    fun `HM-21 a new colony can be placed in a free hive`() = runTest {
        val hive = newHive("7")

        val colony = create(placing = Placing(hive))

        val placement = open().single()
        assertEquals(colony.meta.id, placement.colonyId)
        assertEquals(hive, placement.hiveId)
        assertEquals(TODAY, placement.from)
        assertNull(placement.to)
    }

    @Test
    fun `HM-31 a hive with an open placement takes no second colony and nothing is saved`() = runTest {
        val hive = newHive("7")
        create(placing = Placing(hive))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED)),
            colonies.create(ColonyInput(name = "Zweite"), Placing(hive)),
        )
        assertEquals(1, colonies.observeAll().first().size)
    }

    @Test
    fun `HM-24 leaving active closes the open placement today`() = runTest {
        val colony = create(placing = Placing(newHive("7"), TODAY.minusDays(10)))

        colonies.update(colony.meta.id, ColonyInput(name = "Linde", status = ColonyStatus.DEAD))

        val placement = placementsOf(colony).single()
        assertEquals(TODAY, placement.to)
        assertEquals(emptyList<ColonyPlacement>(), open())
    }

    @Test
    fun `HM-27 returning to active reopens no placement`() = runTest {
        val colony = create(placing = Placing(newHive("7")))
        colonies.update(colony.meta.id, ColonyInput(name = "Linde", status = ColonyStatus.DEAD))

        val result = colonies.update(colony.meta.id, ColonyInput(name = "Linde", status = ColonyStatus.ACTIVE))

        assertEquals(ColonyStatus.ACTIVE, (result as WriteResult.Saved).value.status)
        assertEquals(emptyList<ColonyPlacement>(), open())
    }

    @Test
    fun `BT-12 a colony update keeps the breeding exclusion`() = runTest {
        val colony = create()
        colonies.setBreedingExclusion(colony.meta.id, BreedingExclusion.CHALKBROOD)

        val updated = (colonies.update(colony.meta.id, ColonyInput(name = "Neu")) as WriteResult.Saved).value

        assertEquals("Neu", updated.name)
        assertEquals(BreedingExclusion.CHALKBROOD, updated.breedingExclusion)
        assertEquals(BreedingExclusion.CHALKBROOD, colonies.observe(colony.meta.id).first()!!.breedingExclusion)
    }

    @Test
    fun `an unknown colony cannot be updated, deleted or given an exclusion`() = runTest {
        val unknown = UUID(9, 9)

        assertEquals(WriteResult.NotFound, colonies.update(unknown, ColonyInput()))
        assertEquals(WriteResult.NotFound, colonies.delete(unknown))
        assertEquals(WriteResult.NotFound, colonies.setBreedingExclusion(unknown, null))
    }

    @Test
    fun `HM-25 deleting a colony also deletes its placements`() = runTest {
        val colony = create(placing = Placing(newHive("7")))

        assertEquals(WriteResult.Saved(Unit), colonies.delete(colony.meta.id))

        assertNull(colonies.observe(colony.meta.id).first())
        assertEquals(emptyList<ColonyPlacement>(), colonies.observeAllPlacements().first())
    }

    @Test
    fun `LF-21 deleting several colonies is all or none`() = runTest {
        val a = create(ColonyInput(name = "A"))
        val b = create(ColonyInput(name = "B"))

        assertEquals(WriteResult.NotFound, colonies.deleteAll(listOf(a.meta.id, UUID(9, 9))))
        assertEquals(2, colonies.observeAll().first().size)

        assertEquals(WriteResult.Saved(Unit), colonies.deleteAll(listOf(a.meta.id, b.meta.id)))
        assertEquals(emptyList<Colony>(), colonies.observeAll().first())
    }

    @Test
    fun `HM-32 a placed colony cannot be placed again`() = runTest {
        val colony = create(placing = Placing(newHive("7")))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.COLONY_ALREADY_PLACED)),
            colonies.place(colony.meta.id, Placing(newHive("8"))),
        )
    }

    @Test
    fun `HM-37 only an active colony can be placed`() = runTest {
        val colony = create(ColonyInput(name = "Linde", status = ColonyStatus.DEAD))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_ACTIVE)),
            colonies.place(colony.meta.id, Placing(newHive("7"))),
        )
    }

    @Test
    fun `HM-30 a move closes the open placement and opens the next on the same day`() = runTest {
        val first = newHive("7")
        val second = newHive("8")
        val colony = create(placing = Placing(first, TODAY.minusDays(10)))

        val moved = (colonies.move(colony.meta.id, second, TODAY.minusDays(2)) as WriteResult.Saved).value

        assertEquals(second, moved.hiveId)
        assertEquals(TODAY.minusDays(2), moved.from)
        val all = placementsOf(colony)
        assertEquals(TODAY.minusDays(2), all.single { it.hiveId == first }.to)
        assertEquals(listOf(second), open().map { it.hiveId })
    }

    @Test
    fun `HM-30 a colony without a placement cannot be moved`() = runTest {
        val colony = create()

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_PLACED)),
            colonies.move(colony.meta.id, newHive("7"), TODAY),
        )
    }

    @Test
    fun `HM-36 a move cannot start before the placement it ends`() = runTest {
        val colony = create(placing = Placing(newHive("7"), TODAY.minusDays(5)))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.END_BEFORE_START)),
            colonies.move(colony.meta.id, newHive("8"), TODAY.minusDays(8)),
        )
    }

    @Test
    fun `HM-31 a move into an occupied hive is rejected and keeps the placement`() = runTest {
        val busy = newHive("8")
        create(ColonyInput(name = "Andere"), Placing(busy))
        val colony = create(placing = Placing(newHive("7")))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED)),
            colonies.move(colony.meta.id, busy, TODAY),
        )
        assertNull(placementsOf(colony).single().to)
    }

    @Test
    fun `LO-07 colonies are listed in natural order, those without a name last`() = runTest {
        create(ColonyInput(name = "Volk 10"))
        create(ColonyInput())
        create(ColonyInput(name = "Volk 2"))

        assertEquals(listOf("Volk 2", "Volk 10", null), colonies.observeAll().first().map { it.name })
    }

    @Test
    fun `LO-08 a colony without a name is shown by the number of its hive`() = runTest {
        val named = create(ColonyInput(name = "Linde"))
        val unnamed = create(ColonyInput(), Placing(newHive("12")))
        val nowhere = create(ColonyInput())

        val names = colonies.observeDisplayNames().first()

        assertEquals("Linde", names[named.meta.id])
        assertEquals("12", names[unnamed.meta.id])
        assertNull(names[nowhere.meta.id])
    }
}

class FakeColonyContractTest : ColonyContract() {
    private val fake = FakeColonyRepository()

    override fun repository(): ColonyRepository = fake

    override suspend fun newHive(number: String): UUID = UUID.randomUUID().also { fake.hiveNumbers.value += (it to number) }
}

@RunWith(AndroidJUnit4::class)
class RoomColonyContractTest : ColonyContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): ColonyRepository = RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newHive(number: String): UUID =
        (RoomHiveRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(HiveInput(number)) as WriteResult.Saved).value.meta.id
}
