package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomVarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SugarTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeVarroaTestRepository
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

/** The cases every [VarroaTestRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class VarroaTestContract {
    protected abstract fun repository(): VarroaTestRepository

    /** A colony a test can be of. */
    protected abstract suspend fun newColony(name: String): UUID

    private val tests by lazy { repository() }

    private suspend fun needle(colony: UUID, cleared: Int = 70, date: java.time.LocalDate = TODAY): NeedleTest =
        (tests.create(NeedleTestInput(colony, date, 100, cleared)) as WriteResult.Saved).value

    private suspend fun sugar(colony: UUID, mites: Int = 5): SugarTest =
        (tests.create(SugarTestInput(colony, TODAY, 1524, 830, mites)) as WriteResult.Saved).value

    @Test
    fun `BT-09 a needle test is saved with its colony and fields, newest first`() = runTest {
        val linde = newColony("Linde")
        val older = needle(linde, 70, TODAY.minusDays(7))
        val newer = needle(linde, 45)

        assertEquals(listOf(newer, older), tests.observeNeedleTests().first())
        assertEquals(newer, tests.observeNeedleTest(newer.meta.id).first())
        assertEquals(linde, newer.colonyId)
        assertEquals(45, newer.cellsCleared)
    }

    @Test
    fun `BT-09 an invalid needle test is rejected and nothing is saved`() = runTest {
        val linde = newColony("Linde")

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE)),
            tests.create(NeedleTestInput(linde, TODAY, 100, 101)),
        )
        assertEquals(emptyList<NeedleTest>(), tests.observeNeedleTests().first())
    }

    @Test
    fun `BT-09 an update changes the test but not its colony, and a deleted one is gone`() = runTest {
        val linde = newColony("Linde")
        val other = newColony("Akazie")
        val saved = needle(linde)

        val changed = (tests.update(saved.meta.id, NeedleTestInput(other, TODAY, 100, 80)) as WriteResult.Saved).value
        assertEquals(80, changed.cellsCleared)
        assertEquals(linde, changed.colonyId)
        assertEquals(changed, tests.observeNeedleTest(saved.meta.id).first())

        assertEquals(WriteResult.Saved(Unit), tests.deleteNeedleTest(saved.meta.id))

        assertNull(tests.observeNeedleTest(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, tests.deleteNeedleTest(saved.meta.id))
        assertEquals(WriteResult.NotFound, tests.update(saved.meta.id, NeedleTestInput(linde, TODAY, 100, 80)))
    }

    @Test
    fun `BT-10 a powdered sugar test is saved with its fields`() = runTest {
        val linde = newColony("Linde")

        val saved = sugar(linde)

        assertEquals(listOf(saved), tests.observeSugarTests().first())
        assertEquals(saved, tests.observeSugarTest(saved.meta.id).first())
        assertEquals(listOf(1524, 830, 5), listOf(saved.grossWeightTenths, saved.emptyWeightTenths, saved.mites))
    }

    @Test
    fun `BT-10 a gross weight below the empty weight is rejected`() = runTest {
        val linde = newColony("Linde")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUGAR_GROSS_BELOW_EMPTY)), tests.create(SugarTestInput(linde, TODAY, 800, 830, 5)))
        assertEquals(emptyList<SugarTest>(), tests.observeSugarTests().first())
    }

    @Test
    fun `BT-10 an update changes the sugar test and a deleted one is gone`() = runTest {
        val linde = newColony("Linde")
        val saved = sugar(linde)

        val changed = (tests.update(saved.meta.id, SugarTestInput(linde, TODAY, 1524, 830, 9)) as WriteResult.Saved).value
        assertEquals(9, changed.mites)
        assertEquals(changed, tests.observeSugarTest(saved.meta.id).first())

        assertEquals(WriteResult.Saved(Unit), tests.deleteSugarTest(saved.meta.id))

        assertNull(tests.observeSugarTest(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, tests.deleteSugarTest(saved.meta.id))
        assertEquals(WriteResult.NotFound, tests.update(saved.meta.id, SugarTestInput(linde, TODAY, 1524, 830, 9)))
    }
}

class FakeVarroaTestContractTest : VarroaTestContract() {
    override fun repository(): VarroaTestRepository = FakeVarroaTestRepository()

    // The fake does not check that the colony exists; that rule stays in the Room test.
    override suspend fun newColony(name: String): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomVarroaTestContractTest : VarroaTestContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): VarroaTestRepository = RoomVarroaTestRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newColony(name: String): UUID =
        (RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ColonyInput(name)) as WriteResult.Saved).value.meta.id
}
