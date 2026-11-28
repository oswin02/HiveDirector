package de.oswaldpitscheider.hivedirector.feature.map

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// AM-14, AM-15: the card of the station map, with a stand-in for the native map.
@RunWith(AndroidJUnit4::class)
class StationMapFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val fakes = StationMapFakes()
    private val settings = fakes.map.settings

    private fun text(resId: Int, vararg args: Any): String = ApplicationProvider.getApplicationContext<Application>().getString(resId, *args)

    private fun show() {
        val viewModel = fakes.viewModel()
        viewModel.zoomed(18.0)
        composeRule.setContent {
            StationMapScreen(onBack = {}, viewModel = viewModel, surface = { args ->
                Column {
                    args.pins.forEachIndexed { index, pin ->
                        Button(onClick = { args.onPinTap(index) }) { Text("pin ${pin.kind} ${pin.position.latitude}") }
                    }
                }
            })
        }
    }

    @Test
    fun `AM-14 the apiaries are pins of their own kind with their names, below the stations`() {
        var pins = emptyList<MapPin>()
        val viewModel = fakes.viewModel()
        composeRule.setContent { StationMapScreen(onBack = {}, viewModel = viewModel, surface = { pins = it.pins }) }
        composeRule.waitForIdle()

        assertEquals(PinKind.APIARY_PLACE, pins.first().kind)
        assertEquals("Bergwiese", pins.first().label)
        assertEquals(true, pins.drop(1).all { it.kind == PinKind.STATION })
    }

    @Test
    fun `AM-15 a tap opens the card, Remove takes the station out and the message offers Undo`() {
        settings.chosenWeatherStations.value = listOf(ChosenStation("S1", "Bozen"))
        show()

        composeRule.onNodeWithText("pin STATION 46.5").performClick()

        composeRule.onNodeWithText("Bozen").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_station_distance, 2)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_station_chosen)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_station_remove)).performClick()
        composeRule.waitForIdle()
        assertEquals(emptyList<ChosenStation>(), settings.chosenWeatherStations.value)

        composeRule.onNodeWithText(text(R.string.map_station_undo)).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(ChosenStation("S1", "Bozen")), settings.chosenWeatherStations.value)
    }

    @Test
    fun `AM-15 with 5 stations chosen the card says so and Choose is off`() {
        settings.chosenWeatherStations.value = listOf("S1", "S2", "S3", "S4", "S5").map { ChosenStation(it, it) }
        show()

        composeRule.onNodeWithText("pin STATION 46.67").performClick()

        composeRule.onNodeWithText(text(R.string.map_station_limit)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_station_choose)).assertIsNotEnabled()
    }
}
