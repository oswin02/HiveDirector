package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.feature.reminders.due.dueChipDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.reminders.R as RemindersR

/** MVP flow "set a reminder": Due tab → add → title and date → save → listed in the due overview. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class SetReminderFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun `RM-20 and RM-37 a new reminder is listed in the due overview`() {
        composeRule.onNode(hasText(text(R.string.nav_due))).performClick()
        composeRule.waitForText(text(RemindersR.string.reminders_due_empty))
        composeRule.onNode(hasContentDescription(text(RemindersR.string.reminders_reminder_add))).performClick()

        composeRule.onNode(hasSetTextAction() and hasText(text(RemindersR.string.reminders_reminder_title))).performTextInput("Gläser bestellen")
        // The due date starts with today; the date picker opens and is confirmed.
        val today = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(LocalDate.now())
        composeRule.onNode(hasContentDescription(today, substring = true)).performClick()
        composeRule.onNode(hasText(text(UiR.string.core_ui_ok))).performClick()
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()

        // The title field of the editor also shows the title, so wait until the editor has closed first.
        composeRule.waitUntil(timeoutMillis = 5_000) { composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
        composeRule.waitForText("Gläser bestellen")
        // LF-07: the due date shows as a chip with the short weekday.
        composeRule.onNode(hasText(dueChipDate(LocalDate.now(), composeRule.activity.resources.configuration.locales[0]))).assertExists()
        composeRule.onNode(hasText(text(RemindersR.string.reminders_due_empty))).assertDoesNotExist()
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}
