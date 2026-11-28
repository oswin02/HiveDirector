package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.feature.weather.WeatherRoute
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// GD-06: "Growing degree sum" is an entry of More. GD-20: opening the screen is a step of the trail.
@RunWith(AndroidJUnit4::class)
class MoreWeatherEntryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var opened = 0

    private fun show() = composeRule.setContent {
        MoreScreen({}, {}, {}, {}, {}, {}, {}, onWeather = { opened++ }, onManual = {}, onAbout = {}, unreadSyncNotices = false)
    }

    @Test
    fun `GD-06 More has the entry Growing degree sum, which opens the screen`() {
        show()

        composeRule.onNodeWithText("Growing degree sum").assertIsDisplayed().performClick()
        assertEquals(1, opened)
    }

    @Test
    @Config(qualifiers = "de")
    fun `GD-06 the entry is called Grünland-Temperatursumme in German`() {
        show()

        composeRule.onNodeWithText("Grünland-Temperatursumme").assertIsDisplayed()
    }

    @Test
    fun `GD-20 opening the screen is the step Screen Weather of the trail`() {
        assertEquals("Weather", screenName(WeatherRoute))
    }
}
