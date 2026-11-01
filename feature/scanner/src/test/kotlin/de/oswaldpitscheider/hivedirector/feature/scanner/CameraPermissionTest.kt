package de.oswaldpitscheider.hivedirector.feature.scanner

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.mlkit.vision.barcode.common.Barcode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CameraPermissionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    @Test
    fun `QR-21 before the first scan the app explains why it needs the camera, then asks`() {
        var asked = 0
        composeRule.setContent { CameraExplanation(CameraStep.ASK, onAllow = { asked++ }) }

        composeRule.onNodeWithText(text(R.string.scanner_camera_why)).assertIsDisplayed()
        assertEquals(0, asked)
        composeRule.onNodeWithText(text(R.string.scanner_camera_allow)).performClick()
        assertEquals(1, asked)
    }

    @Test
    fun `QR-21 without the permission the scanner shows how to grant it in the settings`() {
        var opened = false
        composeRule.setContent { CameraExplanation(CameraStep.SETTINGS, onAllow = { opened = true }) }

        composeRule.onNodeWithText(text(R.string.scanner_camera_denied)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.scanner_camera_settings)).performClick()
        assertEquals(true, opened)
    }

    @Test
    fun `QR-20 the on-device ML Kit scanner looks for QR codes only`() {
        assertEquals(listOf(Barcode.FORMAT_QR_CODE), MlKitBarcodeCamera.FORMATS)
    }
}
