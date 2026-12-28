package de.oswaldpitscheider.hivedirector.feature.weather

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.StationYear
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.testing.FakeCacheStore
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeWeatherSource
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

// GD-08: a station removed by swiping comes back with "Undo". GD-17: blooms with the same value are named together.
// GD-27: the next bloom shows an estimated date. GD-29, GD-30: an approximate value is marked in words.
@RunWith(AndroidJUnit4::class)
class WeatherScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fake = FakeSettingsRepository()

    /** The real store writes after a while, so the card stays a moment after the swipe. */
    private val settings = object : SettingsRepository by fake {
        override suspend fun setChosenWeatherStations(value: List<ChosenStation>) {
            withContext(Dispatchers.IO) { Thread.sleep(400) }
            fake.setChosenWeatherStations(value)
        }
    }
    private val bozen = ChosenStation("89190MS", "Bozen")
    private val lana = ChosenStation("86200MS", "Lana")

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    /** The write of the store runs on another thread, so the screen is given time to follow it. */
    private fun settle() = repeat(6) {
        Thread.sleep(300)
        composeRule.waitForIdle()
    }

    @Test
    fun `GD-08 a station removed by swiping comes back with undo`() {
        fake.chosenWeatherStations.value = listOf(bozen, lana)
        val downloader = WeatherDownloader(FakeWeatherSource(), FakeCacheStore(), MutableClock(Instant.parse("2026-06-10T10:00:00Z")), FakeErrorLog()) {}
        val viewModel = WeatherViewModel(downloader, settings, MutableClock(Instant.parse("2026-06-10T10:00:00Z")))
        composeRule.setContent { WeatherScreen(onChooseStation = {}, onBack = {}, viewModel = viewModel) }
        composeRule.waitForIdle()
        Thread.sleep(1000)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Bozen").assertIsDisplayed().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.waitUntil(5000) { composeRule.onAllNodesWithText(text(R.string.weather_undo)).fetchSemanticsNodes().isNotEmpty() }
        settle()
        composeRule.onNodeWithText(text(R.string.weather_undo)).performClick()
        settle()

        composeRule.onNodeWithText("Bozen").assertIsDisplayed()
        assertEquals(listOf(bozen, lana), fake.chosenWeatherStations.value)
    }

    private fun yearOf(year: Int, celsius: Double, through: LocalDate) = StationYear(
        generateSequence(LocalDate.of(year, 1, 1)) { it.plusDays(1) }.takeWhile { !it.isAfter(through) }.associateWith { celsius },
        through,
        Instant.parse("2026-06-10T09:30:00Z"),
    )

    @Test
    fun `GD-27 the card shows the next bloom with an estimated date when last year is held`() {
        fake.chosenWeatherStations.value = listOf(bozen)
        val cache = WeatherCache(
            years = mapOf(bozen.code to mapOf(2025 to yearOf(2025, 2.0, LocalDate.of(2025, 12, 31)), 2026 to yearOf(2026, 0.3, LocalDate.of(2026, 6, 9)))),
        )
        val clock = MutableClock(Instant.parse("2026-06-10T10:00:00Z"))
        val viewModel = WeatherViewModel(WeatherDownloader(FakeWeatherSource(), FakeCacheStore(cache), clock, FakeErrorLog()) {}, fake, clock)
        composeRule.setContent { WeatherScreen(onChooseStation = {}, onBack = {}, viewModel = viewModel) }
        composeRule.waitUntil(5000) { composeRule.onAllNodesWithText("approx.", substring = true).fetchSemanticsNodes().isNotEmpty() }

        composeRule.onNodeWithText("Next: Liverleaf, approx.", substring = true).assertIsDisplayed()
    }

    /** Shows the screen with [station], whose days of this year all have the mean [celsius]. */
    private fun show(station: ChosenStation, celsius: Double) {
        fake.chosenWeatherStations.value = listOf(station)
        val cache = WeatherCache(years = mapOf(station.code to mapOf(2026 to yearOf(2026, celsius, LocalDate.of(2026, 6, 9)))))
        val clock = MutableClock(Instant.parse("2026-06-10T10:00:00Z"))
        val viewModel = WeatherViewModel(WeatherDownloader(FakeWeatherSource(), FakeCacheStore(cache), clock, FakeErrorLog()) {}, fake, clock)
        composeRule.setContent { WeatherScreen(onChooseStation = {}, onBack = {}, viewModel = viewModel) }
        composeRule.waitUntil(5000) { composeRule.onAllNodesWithText("since", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `GD-17 the card names the blooms with the same value together`() {
        show(bozen, 2.0)

        composeRule.onNodeWithText("Forsythia and Winter heath since", substring = true).assertIsDisplayed()
    }

    @Test
    fun `GD-29 the course marks the value of Alpenrose in words as approximate and explains it`() {
        show(ChosenStation("00390SF", "Schöneben"), 1.0)
        composeRule.onNodeWithText("Schöneben").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Alpenrose, approximate value 350: 212.5 to go").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Birch, early bloom, 400:", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.weather_bloom_note_approximate)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `GD-30 the course of a valley station shows neither Alpenrose nor the note on approximate values`() {
        show(bozen, 1.0)
        composeRule.onNodeWithText("Bozen").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Birch, early bloom, 400:", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Alpenrose", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText(text(R.string.weather_bloom_note_approximate)).assertCountEquals(0)
    }
}
