package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.MainActivity
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.waitForText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class MoreTopBarTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `LF-02 the More tab has its own tinted top bar like the other tabs`() {
        val more = composeRule.activity.getString(R.string.app_nav_more)
        composeRule.onNode(hasText(more)).performClick()
        composeRule.waitForText(composeRule.activity.getString(R.string.app_more_settings))

        // Once in the bottom bar, once as the title of the top bar.
        assertEquals(2, composeRule.onAllNodes(hasText(more)).fetchSemanticsNodes().size)
    }
}
