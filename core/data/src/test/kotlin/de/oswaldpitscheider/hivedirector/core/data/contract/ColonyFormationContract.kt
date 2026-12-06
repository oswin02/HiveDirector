package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.FormedColony
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The cases every [ColonyFormationRepository] must pass, the fake as well as Room (ADR 0120): the formation record and its rules.
 * What a formation makes besides (hive, placement, queen, tasks) and the merge belong to Room and stay in its test.
 */
abstract class ColonyFormationContract {
    protected abstract fun repository(): ColonyFormationRepository

    /** A colony a formation can name as its mother. */
    protected abstract suspend fun newColony(): UUID

    private val formations by lazy { repository() }

    private val day = TODAY.minusDays(10)

    private fun split(mother: UUID, date: LocalDate = day) =
        ColonyFormationInput(FormationKind.BROOD_SPLIT, date, mother, broodFrames = 3, foodFrames = 2)

    private suspend fun form(request: ColonyFormationRequest): FormedColony = (formations.form(request) as WriteResult.Saved).value

    @Test
    fun `CF-07 a split makes a colony with its origin and a formation that names the mother`() = runTest {
        val mother = newColony()

        val made = form(ColonyFormationRequest(split(mother), colonyName = "Ableger 1"))

        assertEquals("Ableger 1", made.colony.name)
        assertEquals(ColonyOrigin.SPLIT, made.colony.origin)
        assertEquals(made.colony.meta.id, made.formation.colonyId)
        assertEquals(mother, made.formation.motherColonyId)
        assertEquals(listOf(made.formation), formations.observeAll().first())
        assertEquals(listOf(made.formation), formations.observeOfColony(made.colony.meta.id).first())
        assertEquals(made.formation, formations.observe(made.formation.meta.id).first())
    }

    @Test
    fun `CF-07 the formations are listed newest first, and those of one colony apart`() = runTest {
        val mother = newColony()
        val older = form(ColonyFormationRequest(split(mother, day.minusDays(20))))
        val newer = form(ColonyFormationRequest(split(mother)))

        assertEquals(listOf(newer.formation.meta.id, older.formation.meta.id), formations.observeAll().first().map { it.meta.id })
        assertEquals(listOf(older.formation), formations.observeOfColony(older.colony.meta.id).first())
    }

    @Test
    fun `CF-07 a date in the future or frames out of range are rejected and nothing is saved`() = runTest {
        val mother = newColony()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), formations.form(ColonyFormationRequest(split(mother, TODAY.plusDays(1)))))
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.FORMATION_FRAMES_OUT_OF_RANGE)),
            formations.form(ColonyFormationRequest(split(mother).copy(broodFrames = 31))),
        )
        assertEquals(emptyList<ColonyFormation>(), formations.observeAll().first())
    }

    @Test
    fun `CF-07 a split without a mother colony is rejected`() = runTest {
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.FORMATION_MOTHER_MISSING)),
            formations.form(ColonyFormationRequest(ColonyFormationInput(FormationKind.BROOD_SPLIT, day))),
        )
    }

    @Test
    fun `CF-07 a merge is not formed here`() = runTest {
        val mother = newColony()

        val result = formations.form(ColonyFormationRequest(ColonyFormationInput(FormationKind.MERGE, day, mother)))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_IS_MERGE)), result)
    }

    @Test
    fun `CF-13 a formation changes its date, combs and notes, and keeps kind and mother`() = runTest {
        val mother = newColony()
        val made = form(ColonyFormationRequest(split(mother).copy(notes = "first")))

        val changed = (
            formations.update(
                made.formation.meta.id,
                ColonyFormationInput(FormationKind.PURCHASED, day.minusDays(1), UUID.randomUUID(), broodFrames = 5, foodFrames = 4, notes = "second"),
            ) as WriteResult.Saved
            ).value

        assertEquals(day.minusDays(1), changed.date)
        assertEquals(5, changed.broodFrames)
        assertEquals("second", changed.notes)
        assertEquals(FormationKind.BROOD_SPLIT, changed.kind)
        assertEquals(mother, changed.motherColonyId)
        assertEquals(changed, formations.observe(made.formation.meta.id).first())
    }

    @Test
    fun `CF-13 an invalid update is rejected and the formation stays as it was`() = runTest {
        val mother = newColony()
        val made = form(ColonyFormationRequest(split(mother)))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)),
            formations.update(made.formation.meta.id, split(mother, TODAY.plusDays(1))),
        )
        assertEquals(made.formation, formations.observe(made.formation.meta.id).first())
    }

    @Test
    fun `CF-11 a deleted formation is gone and cannot be changed`() = runTest {
        val mother = newColony()
        val made = form(ColonyFormationRequest(split(mother)))

        assertTrue(formations.delete(made.formation.meta.id) is WriteResult.Saved)

        assertNull(formations.observe(made.formation.meta.id).first())
        assertEquals(emptyList<ColonyFormation>(), formations.observeAll().first())
        assertEquals(WriteResult.NotFound, formations.delete(made.formation.meta.id))
        assertEquals(WriteResult.NotFound, formations.update(made.formation.meta.id, split(mother)))
    }
}

class FakeColonyFormationContractTest : ColonyFormationContract() {
    override fun repository(): ColonyFormationRepository = FakeColonyFormationRepository()

    // The fake does not check that the mother colony exists; that rule stays in the Room test.
    override suspend fun newColony(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomColonyFormationContractTest : ColonyFormationContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): ColonyFormationRepository = RoomColonyFormationRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newColony(): UUID =
        (RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ColonyInput("Mutter")) as WriteResult.Saved).value.meta.id
}
