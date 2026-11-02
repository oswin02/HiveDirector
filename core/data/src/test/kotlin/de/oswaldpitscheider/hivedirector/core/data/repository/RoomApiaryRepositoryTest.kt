package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomApiaryRepositoryTest : DatabaseTest() {

    private val apiaries by lazy { RoomApiaryRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private suspend fun create(name: String): Apiary = (apiaries.create(ApiaryInput(name)) as WriteResult.Saved).value

    private suspend fun createHive(number: String, apiary: Apiary?): Hive =
        (hives.create(HiveInput(number, apiaryId = apiary?.meta?.id)) as WriteResult.Saved).value

    @Test
    fun `a new apiary gets version 1, the current time and this device`() = runTest {
        val apiary = create("Obstwiese")

        assertEquals(1, apiary.meta.version)
        assertEquals(now, apiary.meta.updatedAt)
        assertEquals(device, apiary.meta.updatedBy)
        assertEquals(apiary, apiaries.observe(apiary.meta.id).first())
    }

    @Test
    fun `invalid input is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), apiaries.create(ApiaryInput(" ")))
        assertEquals(emptyList<Apiary>(), apiaries.observeAll().first())
    }

    @Test
    fun `an update increases the version, sets time and device, and keeps the synced version`() = runTest {
        val apiary = create("Obstwiese")
        setSyncedVersion("apiary", apiary.meta.id, 1)
        later()

        val updated = (apiaries.update(apiary.meta.id, ApiaryInput("Waldrand", notes = "Neu")) as WriteResult.Saved).value

        assertEquals(apiary.meta.id, updated.meta.id)
        assertEquals(2, updated.meta.version)
        assertEquals(now, updated.meta.updatedAt)
        assertEquals("Waldrand", updated.name)
        assertEquals(updated, apiaries.observe(apiary.meta.id).first())
        assertEquals("1", column("apiary", apiary.meta.id, "syncedVersion"))
    }

    @Test
    fun `live apiaries are listed by name and updates are observed`() = runTest {
        val b = create("Waldrand")
        create("Obstwiese")

        apiaries.observeAll().test {
            assertEquals(listOf("Obstwiese", "Waldrand"), awaitItem().map { it.name })
            apiaries.delete(b.meta.id)
            assertEquals(listOf("Obstwiese"), awaitItem().map { it.name })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a deleted apiary is a tombstone and can no longer be changed`() = runTest {
        val apiary = create("Obstwiese")
        later()

        assertEquals(WriteResult.Saved(Unit), apiaries.delete(apiary.meta.id))

        assertNull(apiaries.observe(apiary.meta.id).first())
        assertEquals("2", column("apiary", apiary.meta.id, "version"))
        assertEquals(now.toEpochMilli().toString(), column("apiary", apiary.meta.id, "deletedAt"))
        assertEquals(WriteResult.NotFound, apiaries.update(apiary.meta.id, ApiaryInput("Neu")))
        assertEquals(WriteResult.NotFound, apiaries.delete(apiary.meta.id))
    }

    @Test
    fun `HM-03 WA-11 deleting an apiary keeps its hives, ending their stays there today`() = runTest {
        val apiary = create("Obstwiese")
        val other = create("Waldrand")
        val hive = createHive("V-1", apiary)
        val elsewhere = createHive("V-2", other)
        later()

        apiaries.delete(apiary.meta.id)

        val kept = hives.observe(hive.meta.id).first()!!
        assertNull(kept.apiaryId)
        assertEquals(1, kept.meta.version)
        val stay = hives.observeStays(hive.meta.id).first().single()
        assertEquals(apiary.meta.id, stay.apiaryId)
        assertEquals(now.atZone(ZoneOffset.UTC).toLocalDate(), stay.to)
        assertEquals(2, stay.meta.version)
        assertEquals(elsewhere, hives.observe(elsewhere.meta.id).first())
    }

    @Test
    fun `LO-07 apiaries are read in natural order of their name`() = runTest {
        listOf("Stand 10", "Stand 9", "stand 11").forEach { apiaries.create(ApiaryInput(name = it)) }

        assertEquals(listOf("Stand 9", "Stand 10", "stand 11"), apiaries.observeAll().first().map { it.name })
    }
}
