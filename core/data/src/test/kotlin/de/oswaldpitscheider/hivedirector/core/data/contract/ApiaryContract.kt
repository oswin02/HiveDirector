package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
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

/** The cases every [ApiaryRepository] must pass, the fake as well as Room (ADR 0120). */
abstract class ApiaryContract {
    protected abstract fun repository(): ApiaryRepository

    private val apiaries by lazy { repository() }

    private suspend fun create(input: ApiaryInput): Apiary = (apiaries.create(input) as WriteResult.Saved).value

    private suspend fun names() = apiaries.observeAll().first().map { it.name }

    @Test
    fun `HM-01 an apiary with a name only is saved and its optional fields are empty`() = runTest {
        val apiary = create(ApiaryInput("Obstwiese"))

        assertEquals("Obstwiese", apiary.name)
        assertNull(apiary.locationText)
        assertNull(apiary.latitude)
        assertNull(apiary.notes)
        assertEquals(apiary, apiaries.observe(apiary.meta.id).first())
    }

    @Test
    fun `HM-01 location, coordinates and notes are kept`() = runTest {
        val apiary = create(ApiaryInput("Obstwiese", "Am Bach", 46.5, 11.3, "Pacht bis 2030"))

        val found = apiaries.observe(apiary.meta.id).first()!!
        assertEquals("Am Bach", found.locationText)
        assertEquals(46.5, found.latitude)
        assertEquals(11.3, found.longitude)
        assertEquals("Pacht bis 2030", found.notes)
    }

    @Test
    fun `HM-01 a blank name is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), apiaries.create(ApiaryInput(" ")))
        assertEquals(emptyList<String>(), names())
    }

    @Test
    fun `HM-02 only one of latitude and longitude is rejected`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COORDINATES_INCOMPLETE)), apiaries.create(ApiaryInput("A", latitude = 46.5)))
        assertEquals(emptyList<String>(), names())
    }

    @Test
    fun `HM-04 coordinates out of range are rejected`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.LATITUDE_OUT_OF_RANGE)), apiaries.create(ApiaryInput("A", latitude = 91.0, longitude = 11.0)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.LONGITUDE_OUT_OF_RANGE)), apiaries.create(ApiaryInput("A", latitude = 46.0, longitude = 181.0)))
    }

    @Test
    fun `HM-01 an update changes the fields and keeps the id`() = runTest {
        val apiary = create(ApiaryInput("Obstwiese"))

        val updated = (apiaries.update(apiary.meta.id, ApiaryInput("Waldrand", notes = "Neu")) as WriteResult.Saved).value

        assertEquals(apiary.meta.id, updated.meta.id)
        assertEquals(updated, apiaries.observe(apiary.meta.id).first())
        assertEquals("Neu", updated.notes)
    }

    @Test
    fun `HM-01 an invalid update is rejected and the apiary stays as it was`() = runTest {
        val apiary = create(ApiaryInput("Obstwiese"))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), apiaries.update(apiary.meta.id, ApiaryInput("")))
        assertEquals("Obstwiese", apiaries.observe(apiary.meta.id).first()!!.name)
    }

    @Test
    fun `an unknown apiary cannot be updated or deleted`() = runTest {
        assertEquals(WriteResult.NotFound, apiaries.update(UUID(9, 9), ApiaryInput("A")))
        assertEquals(WriteResult.NotFound, apiaries.delete(UUID(9, 9)))
    }

    @Test
    fun `a deleted apiary is no longer listed or found`() = runTest {
        val apiary = create(ApiaryInput("Obstwiese"))
        create(ApiaryInput("Waldrand"))

        assertEquals(WriteResult.Saved(Unit), apiaries.delete(apiary.meta.id))

        assertEquals(listOf("Waldrand"), names())
        assertNull(apiaries.observe(apiary.meta.id).first())
    }

    @Test
    fun `LO-07 apiaries are listed in natural order`() = runTest {
        create(ApiaryInput("Standort 10"))
        create(ApiaryInput("Standort 2"))
        create(ApiaryInput("Standort 1"))

        assertEquals(listOf("Standort 1", "Standort 2", "Standort 10"), names())
    }
}

class FakeApiaryContractTest : ApiaryContract() {
    // The fake stays "not loaded" until its list is set (see FakeApiaryRepository).
    override fun repository(): ApiaryRepository = FakeApiaryRepository().also { it.apiaries.value = emptyList() }
}

@RunWith(AndroidJUnit4::class)
class RoomApiaryContractTest : ApiaryContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): ApiaryRepository = RoomApiaryRepository(env.db, env.clock, env.ids, env.devices) { env.zone }
}
