package de.oswaldpitscheider.hivedirector.navigation

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// UM-01, UM-04: the entry "User manual" in More, in both views.
@RunWith(AndroidJUnit4::class)
class MoreManualEntryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(resId: Int): String = ApplicationProvider.getApplicationContext<Application>().getString(resId)

    private var opened = 0

    private fun show() = composeRule.setContent {
        MoreScreen({}, {}, {}, {}, {}, {}, {}, onWeather = {}, onManual = { opened++ }, onAbout = {}, unreadSyncNotices = false)
    }

    @Test
    fun `UM-01 More has the entry User manual, which opens the manual`() {
        show()

        composeRule.onNodeWithText("User manual").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(text(R.string.app_more_manual)).performClick()
        assertEquals(1, opened)
    }

    @Test
    @Config(qualifiers = "de")
    fun `UM-01 the entry is called Betriebsanleitung in German`() {
        show()

        composeRule.onNodeWithText("Betriebsanleitung").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `UM-04 the screen needs no information about the view, so the entry is always there`() {
        // MoreScreen has no parameter for the view (BU-02): the entry cannot be hidden by it.
        show()

        composeRule.onNodeWithText("User manual").performScrollTo().assertIsDisplayed()
    }
}
