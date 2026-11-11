package de.oswaldpitscheider.hivedirector.feature.scanner

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScannerConsentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    @Test
    fun `QR-55 before the consent the camera view is not composed and the app explains what Google receives`() {
        var cameraComposed = false
        composeRule.setContent {
            ScannerConsentGate(agreed = false, onAgree = {}) { cameraComposed = true }
        }

        composeRule.onNodeWithText(text(R.string.scanner_consent_why)).assertIsDisplayed()
        assertEquals(false, cameraComposed)
    }

    @Test
    fun `QR-55 the explanation says that without the agreement the camera stays off`() {
        assertTrue(text(R.string.scanner_consent_why).contains("camera stays off"))
    }

    @Test
    fun `QR-55 agreeing is reported`() {
        var agreed = 0
        composeRule.setContent { ScannerConsentGate(agreed = false, onAgree = { agreed++ }) {} }

        composeRule.onNodeWithText(text(R.string.scanner_consent_agree)).performClick()

        assertEquals(1, agreed)
    }

    @Test
    fun `QR-55 after the consent the camera view shows`() {
        composeRule.setContent { ScannerConsentGate(agreed = true, onAgree = {}) { Text("camera") } }

        composeRule.onNodeWithText("camera").assertIsDisplayed()
    }

    @Test
    fun `QR-55 while the answer is read neither the camera nor the question show`() {
        var cameraComposed = false
        composeRule.setContent {
            ScannerConsentGate(agreed = null, onAgree = {}) { cameraComposed = true }
        }

        composeRule.onNodeWithText(text(R.string.scanner_consent_agree)).assertDoesNotExist()
        assertEquals(false, cameraComposed)
    }
}
