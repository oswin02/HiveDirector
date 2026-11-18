package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingAssessments
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BreedingAssessmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneOffset
import java.util.UUID

// BT-06: the yearly assessments in the database.
@RunWith(AndroidJUnit4::class)
class RoomBreedingAssessmentRepositoryTest : DatabaseTest() {

    private val assessments by lazy { RoomBreedingAssessmentRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private suspend fun colony(name: String = "Linde"): Colony = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value

    @Test
    fun `BT-06 an assessment is saved with an id from colony and year, and read back newest year first`() = runTest {
        val linde = colony()
        val older = (assessments.create(BreedingAssessmentInput(linde.meta.id, 2024, springDevelopment = 6, winteringIn = 9, winteringOut = 7)) as WriteResult.Saved).value
        val newer = (assessments.create(BreedingAssessmentInput(linde.meta.id, 2025, earlyFlowStrength = 8)) as WriteResult.Saved).value

        assertEquals(BreedingAssessments.id(linde.meta.id, 2025), newer.meta.id)
        assertEquals(listOf(newer, older), assessments.observeAll().first())
        assertEquals(older, assessments.observe(older.meta.id).first())
        assertEquals(1, older.meta.version)
    }

    @Test
    fun `BT-06 a colony has one assessment per year, a missing colony and invalid values are rejected`() = runTest {
        val linde = colony()
        assessments.create(BreedingAssessmentInput(linde.meta.id, 2025))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.ASSESSMENT_YEAR_TAKEN)), assessments.create(BreedingAssessmentInput(linde.meta.id, 2025)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), assessments.create(BreedingAssessmentInput(UUID.randomUUID(), 2025)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE)), assessments.create(BreedingAssessmentInput(linde.meta.id, 2024, winteringIn = 99)))
        assertEquals(1, assessments.observeAll().first().size)
    }

    @Test
    fun `BT-06 an update changes the values but not colony and year`() = runTest {
        val linde = colony()
        val other = colony("Akazie")
        val saved = (assessments.create(BreedingAssessmentInput(linde.meta.id, 2025, winteringIn = 9)) as WriteResult.Saved).value
        later()

        val changed = (assessments.update(saved.meta.id, BreedingAssessmentInput(other.meta.id, 2020, winteringIn = 9, winteringOut = 6)) as WriteResult.Saved).value

        assertEquals(listOf(linde.meta.id, 2025, 6, 2), listOf(changed.colonyId, changed.year, changed.winteringOut, changed.meta.version))
        assertEquals(WriteResult.NotFound, assessments.update(UUID.randomUUID(), BreedingAssessmentInput(linde.meta.id, 2025)))
    }

    @Test
    fun `BT-06 a deleted assessment is made live again by the next one of that year, with a higher version`() = runTest {
        val linde = colony()
        val saved = (assessments.create(BreedingAssessmentInput(linde.meta.id, 2025, winteringIn = 9)) as WriteResult.Saved).value
        later()
        assessments.delete(saved.meta.id)
        assertNull(assessments.observe(saved.meta.id).first())
        later()

        val again = (assessments.create(BreedingAssessmentInput(linde.meta.id, 2025, winteringIn = 5)) as WriteResult.Saved).value

        assertEquals(saved.meta.id, again.meta.id)
        assertEquals(5, again.winteringIn)
        assertEquals(3, again.meta.version)
        assertEquals(listOf(again), assessments.observeAll().first())
        assertEquals(WriteResult.NotFound, assessments.delete(UUID.randomUUID()))
    }

    @Test
    fun `BT-06 HM-25 deleting a colony deletes its assessments with it`() = runTest {
        val linde = colony()
        val akazie = colony("Akazie")
        assessments.create(BreedingAssessmentInput(linde.meta.id, 2025))
        val kept = (assessments.create(BreedingAssessmentInput(akazie.meta.id, 2025)) as WriteResult.Saved).value

        colonies.delete(linde.meta.id)

        assertEquals(listOf(kept), assessments.observeAll().first())
    }
}
