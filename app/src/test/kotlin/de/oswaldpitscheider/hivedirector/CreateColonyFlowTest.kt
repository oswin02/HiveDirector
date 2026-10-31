package de.oswaldpitscheider.hivedirector

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.inject.Inject
import de.oswaldpitscheider.hivedirector.core.ui.R as UiR
import de.oswaldpitscheider.hivedirector.feature.hives.R as HivesR

/** MVP flow "create a colony" (screens and navigation): Colonies tab → add → name → optional hive → save → colony detail. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
@Config(application = HiltTestApplication::class)
class CreateColonyFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var hives: HiveRepository

    @Before
    fun setUp() {
        hiltRule.inject()
        runBlocking { hives.create(HiveInput(number = "V-1", name = "Big blue")) }
    }

    @Test
    fun `HM-20 and HM-21 a new colony placed in a hive opens with that hive`() {
        composeRule.onNode(hasContentDescription(text(HivesR.string.hives_colony_add))).performClick()

        composeRule.onNode(hasSetTextAction() and hasText(text(HivesR.string.hives_colony_name))).performTextInput("Linde")
        composeRule.onNode(hasText(text(HivesR.string.hives_colony_no_hive))).performClick()
        composeRule.waitForText("Big blue")
        composeRule.onNode(hasText("Big blue")).performClick()
        composeRule.onNode(hasText(text(UiR.string.core_ui_save))).performScrollTo().performClick()

        // The detail shows the colony's name as title and the hive it lives in.
        composeRule.waitForText(text(HivesR.string.hives_colony_history))
        composeRule.onNode(hasText("Linde")).assertExists()
        composeRule.onNode(hasText(text(HivesR.string.hives_colony_hive)) and hasText("Big blue")).assertExists()
    }

    private fun text(resId: Int) = composeRule.activity.getString(resId)
}

@OptIn(ExperimentalTestApi::class)
private fun AndroidComposeTestRule<*, out ComponentActivity>.waitForText(text: String) {
    // Room delivers on its own executor, which the Compose idling does not track.
    waitUntilAtLeastOneExists(hasText(text, substring = true), timeoutMillis = 5_000)
}
