package de.oswaldpitscheider.hivedirector.navigation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.MainActivity
import de.oswaldpitscheider.hivedirector.R
import de.oswaldpitscheider.hivedirector.waitForText
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

// LS-05: turning a tablet, resizing a Chromebook window or split screen recreates the activity in a new size.
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class, qualifiers = "w360dp-h720dp")
class WindowSizeChangeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun text(resId: Int) = composeRule.activity.getString(resId)

    private fun tab(resId: Int) =
        composeRule.onNode(hasText(text(resId)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    @Test
    fun `LS-05 a new window size keeps the open area, the open screen, its history and what was typed`() {
        tab(R.string.app_nav_due).performClick()
        composeRule.waitForText(text(RemindersR.string.reminders_due_empty))
        composeRule.onNode(hasContentDescription(text(RemindersR.string.reminders_task_add))).performClick()
        composeRule.onNode(hasSetTextAction() and hasText(text(RemindersR.string.reminders_task_title))).performTextInput("Gläser bestellen")

        RuntimeEnvironment.setQualifiers("w800dp-h1280dp")
        composeRule.activityRule.scenario.recreate()

        // The rail is shown now, with the editor still open and the title kept.
        composeRule.waitForText("Gläser bestellen")
        composeRule.onNode(hasText(text(RemindersR.string.reminders_task_new))).assertExists()
        assertTrue(tab(R.string.app_nav_due).getUnclippedBoundsInRoot().right < 120.dp)
        // Back returns to the due overview of the same area.
        Espresso.pressBack()
        composeRule.waitForText(text(RemindersR.string.reminders_due_empty))
    }
}
