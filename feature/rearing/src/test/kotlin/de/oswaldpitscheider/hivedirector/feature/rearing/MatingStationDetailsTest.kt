package de.oswaldpitscheider.hivedirector.feature.rearing

import android.app.Application
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// RS-25: what the page of a mating station shows, which a ViewModel test cannot check.
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-h2000dp")
class MatingStationDetailsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val station = saturdayStation().copy(
        number = "AT 7", droneLine = "Troiseck", meetingPoint = "Bridge", wardenName = "Anna", wardenPhone = "+39 0471 123456",
    )

    private fun show(outdated: Boolean = false) =
        composeRule.setContent { Column(Modifier.verticalScroll(rememberScrollState())) { StationDetails(station, outdated) } }

    @Test
    fun `RS-25 the page shows the data of the station`() {
        show()

        listOf("AT 7", "B12", "Troiseck", "Bridge", "Anna", "+39 0471 123456", "No drones", "Saturday 08:00–12:00").forEach {
            composeRule.onNodeWithText(it, substring = true).performScrollTo().assertIsDisplayed()
        }
        composeRule.onNodeWithText("€8.00", substring = true).assertExists()
        composeRule.onNodeWithText(UPDATE, substring = true).assertDoesNotExist()
    }

    @Test
    fun `RS-25 a past season is to be updated`() {
        show(outdated = true)

        composeRule.onNodeWithText(UPDATE, substring = true).assertIsDisplayed()
    }

    @Test
    fun `RS-25 a tap on the phone number opens the dialer`() {
        show()

        composeRule.onNodeWithText("+39 0471 123456").performScrollTo().performClick()

        val started = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertEquals(Intent.ACTION_DIAL, started.action)
        assertEquals("+39 0471 123456", started.data?.schemeSpecificPart)
    }

    private companion object {
        const val UPDATE = "data of the season are to be updated"
    }
}
