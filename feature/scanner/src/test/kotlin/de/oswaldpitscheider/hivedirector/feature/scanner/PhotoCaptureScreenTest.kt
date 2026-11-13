package de.oswaldpitscheider.hivedirector.feature.scanner

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

// PH-01: the camera in the app takes photos in a row.
@RunWith(AndroidJUnit4::class)
class PhotoCaptureScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private fun text(resId: Int) = context.getString(resId)

    /** A camera that stores a photo for every step of the signal. */
    private class FakeCamera : PhotoCamera {
        val signals = mutableListOf<Int>()

        @Composable
        override fun Preview(takeSignal: Int, outputDir: File, onSaved: (String) -> Unit, onError: (Throwable) -> Unit, modifier: Modifier) {
            LaunchedEffect(takeSignal) {
                if (takeSignal > 0) {
                    signals += takeSignal
                    onSaved("file:///cache/photos/$takeSignal.jpg")
                }
            }
        }
    }

    @Test
    fun `PH-01 every tap on the shutter takes a photo, the screen counts them and Done leaves`() {
        val camera = FakeCamera()
        var state by mutableStateOf(PhotoCaptureState(remaining = 10))
        var done = 0
        composeRule.setContent {
            PhotoCaptureContent(
                state = state, camera = camera, outputDir = File("cache/photos"),
                onShoot = { state = state.copy(shutter = state.shutter + 1) },
                onSaved = { state = state.copy(taken = state.taken + 1) },
                onError = {}, onFailureShown = {}, onDone = { done++ },
            )
        }

        composeRule.onNodeWithContentDescription(text(R.string.scanner_photo_take)).performClick()
        composeRule.onNodeWithContentDescription(text(R.string.scanner_photo_take)).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(1, 2), camera.signals)
        composeRule.onNodeWithText(context.resources.getQuantityString(R.plurals.scanner_photo_count, 2, 2)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.scanner_photo_done)).performClick()
        assertEquals(1, done)
    }

    @Test
    fun `PH-01 when the inspection can hold no more photos the shutter is off and says why`() {
        composeRule.setContent {
            PhotoCaptureContent(
                state = PhotoCaptureState(remaining = 2, taken = 2), camera = FakeCamera(), outputDir = File("cache/photos"),
                onShoot = {}, onSaved = {}, onError = {}, onFailureShown = {}, onDone = {},
            )
        }

        composeRule.onNodeWithContentDescription(text(R.string.scanner_photo_take)).assertIsNotEnabled()
        composeRule.onNodeWithText(text(R.string.scanner_photo_full)).assertIsDisplayed()
    }

    @Test
    fun `PH-01 with room left the shutter is on`() {
        composeRule.setContent {
            PhotoCaptureContent(
                state = PhotoCaptureState(remaining = 3, taken = 1), camera = FakeCamera(), outputDir = File("cache/photos"),
                onShoot = {}, onSaved = {}, onError = {}, onFailureShown = {}, onDone = {},
            )
        }

        composeRule.onNodeWithContentDescription(text(R.string.scanner_photo_take)).assertIsEnabled()
    }

    @Test
    fun `PH-01 QR-21 before the first photo the app explains why it needs the camera, in words about photos`() {
        composeRule.setContent { CameraExplanation(CameraStep.ASK, onAllow = {}, why = R.string.scanner_camera_why_photo, title = R.string.scanner_camera_title_photo) }

        composeRule.onNodeWithText(text(R.string.scanner_camera_why_photo)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.scanner_camera_title_photo)).assertIsDisplayed()
        assert(text(R.string.scanner_camera_why_photo).contains("photo"))
    }

    @Test
    fun `a failed shot says so`() {
        composeRule.setContent {
            PhotoCaptureContent(
                state = PhotoCaptureState(remaining = 3, failed = true), camera = FakeCamera(), outputDir = File("cache/photos"),
                onShoot = {}, onSaved = {}, onError = {}, onFailureShown = {}, onDone = {},
            )
        }

        composeRule.onNodeWithText(text(R.string.scanner_photo_failed)).assertIsDisplayed()
    }
}
