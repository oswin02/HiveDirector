package de.oswaldpitscheider.hivedirector.feature.reminders.permission

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.feature.reminders.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PermissionExplanationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<android.app.Application>().getString(resId)

    @Test
    fun `RM-33 the app explains why it needs notifications before Android asks`() {
        var asked = 0
        composeRule.setContent { PermissionExplanation(PermissionStep.NOTIFICATIONS, onAllow = { asked++ }) }

        composeRule.onNodeWithText(text(R.string.reminders_permission_notifications_text)).assertIsDisplayed()
        assertEquals(0, asked)
        composeRule.onNodeWithText(text(R.string.reminders_permission_allow_notifications)).performClick()
        assertEquals(1, asked)
    }

    @Test
    fun `RM-32 the app explains why it needs alarms and that it works without them`() {
        var asked = false
        composeRule.setContent { PermissionExplanation(PermissionStep.ALARMS, onAllow = { asked = true }) }

        composeRule.onNodeWithText(text(R.string.reminders_permission_alarms_text)).assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.reminders_permission_allow_alarms)).performClick()
        assertTrue(asked)
    }
}
