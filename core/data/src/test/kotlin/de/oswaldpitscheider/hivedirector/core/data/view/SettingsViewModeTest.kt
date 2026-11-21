package de.oswaldpitscheider.hivedirector.core.data.view

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsViewModeTest : DatabaseTest() {

    private val settings = FakeSettingsRepository()

    private fun view() = SettingsViewMode(settings, db)

    @Test
    fun `BU-17 a new installation starts in the simplified view and keeps that first answer`() = runTest {
        assertFalse(view().extended.first())
        assertEquals(false, settings.extendedView.value)
    }

    @Test
    fun `BU-17 a device with business records starts in the extended view`() = runTest {
        insert("vehicle") {
            put("name", "Pick-up")
            put("active", 1)
        }

        assertTrue(view().extended.first())
        assertEquals(true, settings.extendedView.value)
    }

    @Test
    fun `BU-17 a device with breeding records starts in the extended view`() = runTest {
        val colony = insertColony()
        insert("breeding_assessment") {
            put("colonyId", colony.toString())
            put("year", 2025)
        }

        assertTrue(view().extended.first())
    }

    @Test
    fun `BU-17 once decided only the beekeeper's choice counts, records added later change nothing`() = runTest {
        assertFalse(view().extended.first())
        insert("vehicle") {
            put("name", "Pick-up")
            put("active", 1)
        }

        assertFalse(view().extended.first())
    }

    @Test
    fun `BU-02 the chosen view is kept`() = runTest {
        val view = view()
        view.setExtended(true)
        assertTrue(view.extended.first())
        view.setExtended(false)
        assertFalse(view.extended.first())
    }
}
