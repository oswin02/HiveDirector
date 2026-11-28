package de.oswaldpitscheider.hivedirector.feature.map

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.map.MapStart
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapOverlaysTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    @Test
    fun `AM-07 the attribution is visible and opens the copyright page`() {
        val opened = mutableListOf<String>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        composeRule.setContent { CompositionLocalProvider(LocalUriHandler provides handler) { MapAttribution() } }

        composeRule.onNodeWithText("© OpenStreetMap contributors").assertIsDisplayed().performClick()

        assertEquals(listOf("https://www.openstreetmap.org/copyright"), opened)
    }

    @Test
    fun `AM-10 the banner says that the map is unavailable`() {
        composeRule.setContent { MapUnavailableBanner() }

        composeRule.onNodeWithText(text(R.string.map_unavailable)).assertIsDisplayed()
    }

    @Test
    fun `AM-03 the buttons plus and minus count the zoom steps for the map`() {
        var steps = 0
        composeRule.setContent {
            MapBox(
                frame = MapFrame(showSurface = true),
                args = MapSurfaceArgs("{}", MapView.Camera(MapStart.of(null, null))),
                surface = { steps = it.zoomSteps },
                // The map fills its space on a screen; without it the attribution would cover the buttons.
                modifier = Modifier.fillMaxSize(),
            )
        }

        composeRule.onNodeWithContentDescription(text(R.string.map_zoom_in)).performClick()
        composeRule.onNodeWithContentDescription(text(R.string.map_zoom_in)).performClick()
        composeRule.onNodeWithContentDescription(text(R.string.map_zoom_out)).performClick()
        composeRule.waitForIdle()

        assertEquals(1, steps)
    }
}
