package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveTypeSettingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomHiveTypeSettingRepositoryTest : DatabaseTest() {

    private val settings by lazy { RoomHiveTypeSettingRepository(db, clock, devices) }

    @Test
    fun `HT-11 the first change of a type makes its record with the id of the type, every later one changes that record`() = runTest {
        val first = (settings.save(HiveTypeSettingInput(HiveType.DADANT, "Dadant 12", LabelColour.TEAL, true, "2,25")) as WriteResult.Saved).value
        assertEquals(HiveTypeSetting.idOf(HiveType.DADANT), first.meta.id)
        assertEquals(1, first.meta.version)
        later()

        val second = (settings.save(HiveTypeSettingInput(HiveType.DADANT, combWeightKg = "2,5")) as WriteResult.Saved).value

        assertEquals(listOf(2, Grams(2_500), null), listOf(second.meta.version, second.combWeight, second.name))
        assertEquals(listOf(second), settings.observeAll().first())
    }

    @Test
    fun `HT-11 reset returns a type to its defaults and a record deleted elsewhere is brought back by a new change`() = runTest {
        settings.save(HiveTypeSettingInput(HiveType.ZANDER, "Zander 2", LabelColour.GREY, false, "2"))
        later()

        assertEquals(WriteResult.Saved(Unit), settings.reset(HiveType.ZANDER))

        val reset = settings.observeAll().first().single()
        assertEquals(listOf(null, null, null, null), listOf(reset.name, reset.colour, reset.removalAllowed, reset.combWeight))
        assertEquals(WriteResult.Saved(Unit), settings.reset(HiveType.DADANT))
    }

    @Test
    fun `HT-11 an invalid value is rejected and nothing is saved`() = runTest {
        val result = settings.save(HiveTypeSettingInput(HiveType.DADANT, "x".repeat(21)))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_TOO_LONG)), result)
        assertNull(settings.observeAll().first().firstOrNull())
    }
}
