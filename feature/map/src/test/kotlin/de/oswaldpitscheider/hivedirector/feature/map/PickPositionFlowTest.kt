package de.oswaldpitscheider.hivedirector.feature.map

import android.app.Application
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.PickedPosition
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR

// AM-02: the placing flow, with a stand-in for the native map.
@RunWith(AndroidJUnit4::class)
class PickPositionFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val picked = PickedPosition()
    private var closed = 0

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    @Test
    fun `AM-02 a tap on the map shows the coordinates, and using them hands them over and closes the map`() {
        val viewModel = PickPositionViewModel(null, LastPosition(), MapFakes().session(), picked)
        composeRule.setContent {
            PickPositionScreen(onClose = { closed++ }, viewModel = viewModel, surface = { args ->
                Button(onClick = { args.onTap(GeoPoint(46.5, 11.25)) }) { Text("tap the map") }
            })
        }
        composeRule.onNodeWithText(text(R.string.map_use_position)).assertIsNotEnabled()

        composeRule.onNodeWithText("tap the map").performClick()
        composeRule.onNodeWithText("46.5, 11.25").assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.map_use_position)).assertIsEnabled().performClick()

        assertEquals(GeoPoint(46.5, 11.25), picked.position.value)
        assertEquals(1, closed)
    }

    @Test
    fun `AM-02 cancel closes the map and hands nothing over`() {
        val viewModel = PickPositionViewModel(GeoPoint(46.5, 11.25), LastPosition(), MapFakes().session(), picked)
        composeRule.setContent { PickPositionScreen(onClose = { closed++ }, viewModel = viewModel, surface = {}) }

        composeRule.onNodeWithText(text(UiR.string.core_ui_cancel)).performClick()

        assertEquals(null, picked.position.value)
        assertEquals(1, closed)
    }
}
