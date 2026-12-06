package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomApiaryRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHiveRepository
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [HiveRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class HiveContract {
    protected abstract fun repository(): HiveRepository

    /** An apiary the hives can stand at. */
    protected abstract suspend fun newApiary(name: String): UUID

    /** Puts a colony into the hive, so that the hive has an open placement (HM-16). */
    protected abstract suspend fun occupy(hiveId: UUID)

    private val hives by lazy { repository() }

    private val taken = WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_TAKEN))
    private val occupied = WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))

    private suspend fun create(number: String, apiaryId: UUID? = null): Hive =
        (hives.create(HiveInput(number, apiaryId = apiaryId)) as WriteResult.Saved).value

    private suspend fun numbers() = hives.observeAll().first().map { it.number.value }

    @Test
    fun `HM-10 a hive with a number only is saved and starts active`() = runTest {
        val hive = create("V-1")

        assertEquals(HiveStatus.ACTIVE, hive.status)
        assertNull(hive.apiaryId)
        assertEquals(hive, hives.observe(hive.meta.id).first())
    }

    @Test
    fun `HM-11 a number with a pipe is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_CONTAINS_PIPE)), hives.create(HiveInput("A|1")))
        assertEquals(emptyList<String>(), numbers())
    }

    @Test
    fun `HM-17 a blank number is rejected`() = runTest {
        assertTrue(hives.create(HiveInput("  ")) is WriteResult.Rejected)
        assertEquals(emptyList<String>(), numbers())
    }

    @Test
    fun `HM-12 a number used by another live hive is rejected, ignoring case and spaces`() = runTest {
        create("V-2026-014")
        create("Ä-1")

        assertEquals(taken, hives.create(HiveInput("v-2026-014")))
        assertEquals(taken, hives.create(HiveInput(" V-2026-014 ")))
        assertEquals(taken, hives.create(HiveInput("ä-1")))
        assertEquals(2, numbers().size)
    }

    @Test
    fun `HM-12 renaming to the number of another hive is rejected, keeping its own number is not`() = runTest {
        create("V-1")
        val hive = create("V-2")

        assertEquals(taken, hives.update(hive.meta.id, HiveInput("v-1")))
        assertTrue(hives.update(hive.meta.id, HiveInput("v-2")) is WriteResult.Saved)
    }

    @Test
    fun `HM-12 the number of a deleted hive can be used again`() = runTest {
        val old = create("V-1")
        hives.delete(old.meta.id)

        assertTrue(hives.create(HiveInput("V-1")) is WriteResult.Saved)
    }

    @Test
    fun `HM-10 an update changes the fields and keeps the id`() = runTest {
        val hive = create("V-1")

        val updated = (hives.update(hive.meta.id, HiveInput("V-1", name = "Linde", notes = "Blau")) as WriteResult.Saved).value

        assertEquals(hive.meta.id, updated.meta.id)
        assertEquals("Linde", updated.name)
        assertEquals(updated, hives.observe(hive.meta.id).first())
    }

    @Test
    fun `HM-11 an invalid update is rejected and the hive stays as it was`() = runTest {
        val hive = create("V-1")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_CONTAINS_PIPE)), hives.update(hive.meta.id, HiveInput("A|1")))
        assertEquals("V-1", hives.observe(hive.meta.id).first()!!.number.value)
    }

    @Test
    fun `QR-25 a hive from a label printed in advance keeps the UUID of the label`() = runTest {
        val labelId = UUID(3, 3)

        val hive = (hives.create(HiveInput("V-007", name = "Neu"), id = labelId) as WriteResult.Saved).value

        assertEquals(labelId, hive.meta.id)
        assertEquals(hive, hives.observe(labelId).first())
    }

    @Test
    fun `QR-25 a hive is not created twice with the same UUID, and its number must be free`() = runTest {
        val labelId = UUID(3, 3)
        hives.create(HiveInput("V-007"), id = labelId)
        create("V-008")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_EXISTS)), hives.create(HiveInput("V-009"), id = labelId))
        assertEquals(taken, hives.create(HiveInput("v-008"), id = UUID(4, 4)))
    }

    @Test
    fun `QR-24 a deleted hive is recognised by its UUID`() = runTest {
        val hive = create("V-1")
        val live = create("V-2")
        hives.delete(hive.meta.id)

        assertTrue(hives.isDeleted(hive.meta.id))
        assertFalse(hives.isDeleted(live.meta.id))
        assertFalse(hives.isDeleted(UUID(9, 9)))
    }

    @Test
    fun `HM-16 a hive with an open placement cannot be retired`() = runTest {
        val hive = create("V-1")
        occupy(hive.meta.id)

        assertEquals(occupied, hives.update(hive.meta.id, HiveInput("V-1", status = HiveStatus.RETIRED)))
        assertEquals(HiveStatus.ACTIVE, hives.observe(hive.meta.id).first()!!.status)
        assertTrue(hives.update(hive.meta.id, HiveInput("V-1", name = "Linde")) is WriteResult.Saved)
    }

    @Test
    fun `HM-16 a hive with an open placement cannot be deleted`() = runTest {
        val hive = create("V-1")
        occupy(hive.meta.id)

        assertEquals(occupied, hives.delete(hive.meta.id))
        assertEquals(hive, hives.observe(hive.meta.id).first())
    }

    @Test
    fun `LF-21 several hives are deleted together`() = runTest {
        val first = create("V-1")
        val second = create("V-2")
        create("V-3")

        assertEquals(WriteResult.Saved(Unit), hives.deleteAll(listOf(first.meta.id, second.meta.id)))

        assertEquals(listOf("V-3"), numbers())
    }

    @Test
    fun `LF-21 one hive with a colony stops the deletion of all selected hives`() = runTest {
        val empty = create("V-1")
        val full = create("V-2")
        occupy(full.meta.id)

        assertEquals(occupied, hives.deleteAll(listOf(empty.meta.id, full.meta.id)))

        assertEquals(2, numbers().size)
    }

    @Test
    fun `an unknown hive cannot be updated or deleted`() = runTest {
        assertEquals(WriteResult.NotFound, hives.update(UUID(9, 9), HiveInput("V-1")))
        assertEquals(WriteResult.NotFound, hives.delete(UUID(9, 9)))
    }

    @Test
    fun `LO-07 hives are listed in natural order of their number`() = runTest {
        create("V-10")
        create("V-2")
        create("v-3")

        assertEquals(listOf("V-2", "v-3", "V-10"), numbers())
    }

    @Test
    fun `WA-11 a new hive with an apiary stands there from today, and its history lists the stay`() = runTest {
        val home = newApiary("Obstwiese")

        val hive = create("V-1", home)

        assertEquals(home, hives.observe(hive.meta.id).first()!!.apiaryId)
        val stay = hives.observeStays(hive.meta.id).first().single()
        assertEquals(home to TODAY, stay.apiaryId to stay.from)
        assertNull(stay.to)
    }

    @Test
    fun `WA-12 a migration moves all chosen hives on the day`() = runTest {
        val home = newApiary("Obstwiese")
        val crop = newApiary("Raps")
        val v1 = create("V-1", home)
        val v2 = create("V-2", home)

        assertEquals(WriteResult.Saved(Unit), hives.migrate(listOf(v1.meta.id, v2.meta.id), crop, TODAY))

        assertEquals(listOf(crop, crop), hives.observeAll().first().map { it.apiaryId })
        val history = hives.observeStays(v1.meta.id).first()
        assertEquals(listOf(crop, home), history.map { it.apiaryId })
        assertEquals(TODAY, history.last().to)
        assertEquals(4, hives.observeAllStays().first().size)
    }

    @Test
    fun `WA-12 a date in the future moves no hive`() = runTest {
        val home = newApiary("Obstwiese")
        val crop = newApiary("Raps")
        val v1 = create("V-1", home)

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), hives.migrate(listOf(v1.meta.id), crop, TODAY.plusDays(1)))

        assertEquals(home, hives.observe(v1.meta.id).first()!!.apiaryId)
        assertEquals(1, hives.observeStays(v1.meta.id).first().size)
    }

    @Test
    fun `WA-13 editing a hive does not change its apiary`() = runTest {
        val home = newApiary("Obstwiese")
        val crop = newApiary("Raps")
        val hive = create("V-1", home)

        hives.update(hive.meta.id, HiveInput("V-1", name = "Blau", apiaryId = crop))

        assertEquals(home, hives.observe(hive.meta.id).first()!!.apiaryId)
    }

    @Test
    fun `WA-11 deleting a hive removes its stays from the history`() = runTest {
        val hive = create("V-1", newApiary("Obstwiese"))

        hives.delete(hive.meta.id)

        assertEquals(emptyList<Any>(), hives.observeAllStays().first())
    }

    @Test
    fun `HT-01 a hive keeps its predefined or own type`() = runTest {
        val own = UUID(5, 5)
        val hive = (hives.create(HiveInput(number = "V-1", type = HiveType.ZANDER)) as WriteResult.Saved).value

        assertEquals(HiveType.ZANDER, hives.observe(hive.meta.id).first()!!.type)
        hives.update(hive.meta.id, HiveInput(number = "V-1", ownTypeId = own))
        val read = hives.observe(hive.meta.id).first()!!
        assertNull(read.type)
        assertEquals(own, read.ownTypeId)
    }
}

class FakeHiveContractTest : HiveContract() {
    private val fake = FakeHiveRepository().also { it.hives.value = emptyList() }

    override fun repository(): HiveRepository = fake

    // The fake does not check that an apiary exists.
    override suspend fun newApiary(name: String): UUID = UUID.randomUUID()

    override suspend fun occupy(hiveId: UUID) {
        fake.occupied += hiveId
    }
}

@RunWith(AndroidJUnit4::class)
class RoomHiveContractTest : HiveContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): HiveRepository = RoomHiveRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun newApiary(name: String): UUID =
        (RoomApiaryRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ApiaryInput(name)) as WriteResult.Saved).value.meta.id

    override suspend fun occupy(hiveId: UUID) {
        val colonies = RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }
        colonies.create(ColonyInput(name = "Linde"), Placing(hiveId))
    }
}
