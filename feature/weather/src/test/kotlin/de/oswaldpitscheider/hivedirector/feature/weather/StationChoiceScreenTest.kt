package de.oswaldpitscheider.hivedirector.feature.weather

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCacheStore
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeWeatherSource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

// AM-13: the action "Map" in the title bar of the choice (GD-07).
@RunWith(AndroidJUnit4::class)
class StationChoiceScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val source = FakeWeatherSource()
    private var opened = 0

    private val mapAction: String get() = text(R.string.weather_map)

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    private fun show() {
        val downloader = WeatherDownloader(source, FakeCacheStore(), MutableClock(Instant.parse("2026-06-10T10:00:00Z")), FakeErrorLog()) {}
        val apiaries = FakeApiaryRepository().apply { this.apiaries.value = emptyList() }
        val viewModel = StationChoiceViewModel(downloader, FakeSettingsRepository(), apiaries) { "en" }
        composeRule.setContent { StationChoiceScreen(onBack = {}, onOpenMap = { opened++ }, viewModel = viewModel) }
        composeRule.waitForIdle()
    }

    @Test
    fun `AM-13 the choice offers Map in its title bar`() {
        source.stationAnswer = WeatherResult.Success(listOf(station("S1", de = "Bozen")))
        show()

        composeRule.onNodeWithContentDescription(mapAction).assertIsDisplayed().performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `AM-13 without a list of stations there is no map to open`() {
        source.stationAnswer = WeatherResult.NoConnection("no connection")
        show()

        composeRule.onNodeWithText(text(R.string.weather_list_no_connection)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(mapAction).assertDoesNotExist()
    }
}
