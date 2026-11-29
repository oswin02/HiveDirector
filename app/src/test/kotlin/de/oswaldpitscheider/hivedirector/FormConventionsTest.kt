package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.settings.R as SettingsR

/** LF-16: the message after saving in the settings. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp")
class FormConventionsTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
        // The app reads the device settings on the main thread; seeding runs its queue until they are read (#79).
        composeRule.seed { }
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun openMore() {
        composeRule.waitFor(hasText(text(R.string.app_nav_more)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
    }

    @Test
    fun `LF-16 saving the label page in the settings is confirmed with a message`() {
        openMore()
        composeRule.waitFor(hasText(text(R.string.app_more_settings))).performClick()
        composeRule.waitFor(hasSetTextAction() and hasText(text(SettingsR.string.settings_labels_margin))).performScrollTo()
            .performTextReplacement("12")

        composeRule.waitFor(hasText(text(UiR.string.core_ui_save)) and isEnabled()).performScrollTo().performClick()

        composeRule.waitForText(text(SettingsR.string.settings_saved))
    }
}
