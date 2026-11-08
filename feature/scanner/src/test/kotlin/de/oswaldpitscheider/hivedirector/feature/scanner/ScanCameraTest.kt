package de.oswaldpitscheider.hivedirector.feature.scanner

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScanCameraTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val torch = ApplicationProvider.getApplicationContext<Application>().getString(R.string.scanner_torch)

    /** A camera that says whether it has a torch and remembers what it was told. */
    private class FakeCamera(private val hasTorch: Boolean) : BarcodeCamera {
        val torchCalls = mutableListOf<Boolean>()

        @Composable
        override fun Preview(onCode: (String) -> Unit, torchOn: Boolean, onTorchAvailable: (Boolean) -> Unit, modifier: Modifier) {
            LaunchedEffect(Unit) { onTorchAvailable(hasTorch) }
            LaunchedEffect(torchOn) { torchCalls += torchOn }
        }
    }

    @Test
    fun `QR-54 the torch is off when the camera opens and the symbol switches it on and off`() {
        val camera = FakeCamera(hasTorch = true)
        composeRule.setContent { ScanCamera(onCode = {}, camera = camera) }

        composeRule.onNodeWithContentDescription(torch).assertIsOff()
        composeRule.onNodeWithContentDescription(torch).performClick()
        composeRule.onNodeWithContentDescription(torch).assertIsOn()
        composeRule.onNodeWithContentDescription(torch).performClick()
        composeRule.onNodeWithContentDescription(torch).assertIsOff()
        composeRule.runOnIdle { assertEquals(listOf(false, true, false), camera.torchCalls) }
    }

    @Test
    fun `QR-54 a phone without a torch shows no symbol`() {
        composeRule.setContent { ScanCamera(onCode = {}, camera = FakeCamera(hasTorch = false)) }

        composeRule.onNodeWithContentDescription(torch).assertDoesNotExist()
    }

    @Test
    fun `QR-54 a camera view opened again starts with the torch off`() {
        val camera = FakeCamera(hasTorch = true)
        var shown by mutableStateOf(true)
        composeRule.setContent { if (shown) ScanCamera(onCode = {}, camera = camera) }

        composeRule.onNodeWithContentDescription(torch).performClick()
        composeRule.runOnIdle { shown = false }
        composeRule.runOnIdle { shown = true }

        composeRule.onNodeWithContentDescription(torch).assertIsOff()
    }
}
