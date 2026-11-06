package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.OwnHiveTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomOwnHiveTypeRepositoryTest : DatabaseTest() {

    private val types by lazy { RoomOwnHiveTypeRepository(db, clock, ids, devices) }
    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private suspend fun create(name: String): OwnHiveType = (types.create(OwnHiveTypeInput(name)) as WriteResult.Saved).value

    private val taken = WriteResult.Rejected(setOf(ValidationError.OWN_TYPE_NAME_TAKEN))

    @Test
    fun `HT-04 own types are added, listed in natural order and renamed`() = runTest {
        val warre = create("Warré")
        create("Box 10")
        create("Box 2")

        assertEquals(listOf("Box 2", "Box 10", "Warré"), types.observeAll().first().map { it.name })

        val renamed = (types.update(warre.meta.id, OwnHiveTypeInput("Warré flach")) as WriteResult.Saved).value
        assertEquals(2, renamed.meta.version)
        assertEquals("Warré flach", types.observeAll().first().last().name)
    }

    @Test
    fun `HT-04 a name another live own type has is rejected, ignoring case, its own name is not`() = runTest {
        val warre = create("Warré")
        val box = create("Box")

        assertEquals(taken, types.create(OwnHiveTypeInput(" warré ")))
        assertEquals(taken, types.update(box.meta.id, OwnHiveTypeInput("WARRÉ")))
        assertEquals("warré", (types.update(warre.meta.id, OwnHiveTypeInput("warré")) as WriteResult.Saved).value.name)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), types.create(OwnHiveTypeInput(" ")))
    }

    @Test
    fun `HT-06 an own type a live hive has cannot be deleted, the usage is counted, an unused one is deleted`() = runTest {
        val warre = create("Warré")
        val box = create("Box")
        hives.create(HiveInput(number = "V-1", ownTypeId = warre.meta.id))
        hives.create(HiveInput(number = "V-2", ownTypeId = warre.meta.id))

        assertEquals(mapOf(warre.meta.id to 2), types.observeUsage().first())
        assertEquals(WriteResult.Rejected(setOf(ValidationError.OWN_TYPE_IN_USE)), types.delete(warre.meta.id))
        assertEquals(WriteResult.Saved(Unit), types.delete(box.meta.id))
        assertEquals(listOf("Warré"), types.observeAll().first().map { it.name })
        // The name of a deleted type is free again.
        create("Box")
    }

    @Test
    fun `HT-06 a deleted hive does not keep its own type in use`() = runTest {
        val warre = create("Warré")
        val hive = (hives.create(HiveInput(number = "V-1", ownTypeId = warre.meta.id)) as WriteResult.Saved).value
        hives.delete(hive.meta.id)

        assertEquals(WriteResult.Saved(Unit), types.delete(warre.meta.id))
    }

    @Test
    fun `HT-10 an own type keeps its colour, also when it changes`() = runTest {
        val warre = (types.create(OwnHiveTypeInput("Warré", LabelColour.OLIVE)) as WriteResult.Saved).value
        assertEquals(LabelColour.OLIVE, types.observeAll().first().single().colour)

        types.update(warre.meta.id, OwnHiveTypeInput("Warré", LabelColour.GREY))
        assertEquals(LabelColour.GREY, types.observeAll().first().single().colour)
    }

    @Test
    fun `HT-12 HV-20 an own type keeps whether honey can be removed and the weight of its honey comb`() = runTest {
        val warre = (types.create(OwnHiveTypeInput("Warré", removalAllowed = false, combWeightKg = "1,8")) as WriteResult.Saved).value
        assertEquals(listOf(false, Grams(1_800)), listOf(warre.removalAllowed, warre.combWeight))

        val changed = (types.update(warre.meta.id, OwnHiveTypeInput("Warré", removalAllowed = true)) as WriteResult.Saved).value

        assertEquals(listOf(true, null), listOf(changed.removalAllowed, changed.combWeight))
    }
}
